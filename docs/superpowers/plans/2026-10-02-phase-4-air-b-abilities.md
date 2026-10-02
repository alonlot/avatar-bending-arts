# Phase 4B - Air Abilities (against Plan 1D's real engine)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** All sixteen Air Nomad techniques of the air spec's section 2 tables, plus the two spec
open items the controller has already ruled on (Yangchen's non-lethal suffocation, R-SUFFOCATE;
unassisted flight as the zero-attachment payoff, R-FLIGHT), built on the engine Plan 1D actually
shipped: 17 families, 43 registered ability ids, every one server-authoritative, every world edit
going through the shared vetoable routine, every cast wired to Plan 4A's spiritual-awareness
unreliability band and chi conditions, every animation clip following the 2026-10-02 pose
reference, every sound played through Plan 4C's code-side cue layering.

**Architecture:** One generic `AirTechnique` (`ServerAbility`) per registered id, built from a pure
roster row (`AirTuning`) plus a body lambda that lives in the family class (`ability/air/AirBlast`,
...). Bodies are assembled from four air primitives this plan adds and tests first:
`AirProjectileConstruct` (one travelling air current - packet, bullet, ball, crescent, blade,
wake - modelled exactly on 1D's `FireProjectileConstruct`), `AirChannels` (server-side
"hold to maintain" states ticked per player: shields, rides, streams, projection), `AirForce`
(push / deflect / return-to-sender for living entities, items, vanilla projectiles and other
benders' constructs) and `primitive/AirWorldEdit` (extinguish, scatter snow, shear plants, cut
`avatarbending:air_cuttable`, cool lava - all through `FireWorldEdit`'s own capture/event/restore
routine). All 4A/4C names are touched only in `core/air/bending/AirLinks`.

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5,
playerAnimator 1.0.2-rc1+1.20 (patched, already on the classpath), Python 3 (clip generator only).

**Specs (binding):**
- `docs/superpowers/specs/2026-09-17-air-nomads-design.md` - section 2 (abilities, inputs,
  animation briefs), section 3 (staff as focus), section 9 (sound palette), section 10 (open items)
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` - 5.2, 5.3, 5.4 (world edits),
  7.2 (windup -> release -> recover), 10.1 (sound tiers)
- `docs/superpowers/specs/2026-10-02-animation-pose-reference.md` - section 4 (air stills AA-1..AA-13,
  Baguazhang notes), 5.4 (air ability map), 6 item 5 (Breath of Wind arms)
- Rules: `C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md` (read it before Task 0; every rule applies)
- Ledger rulings: `.superpowers/sdd/phase-4/progress.md` (R-SPLIT, R-SPIRIT, R-FLIGHT, R-SUFFOCATE,
  R-WORLD, R-SOUND, R-AIRDATA, R-REGISTRIES, R-CHIWIRE, R-BISON, R-TIERS, R-ANIM, R-SURF, and the
  carried R-BRACKET-TIER)

---

## Ordered dependencies (read before Task 0)

Plan 4B is the third air plan. Neither 4A nor 4C has been executed when this plan is written
(ledger RESUME POINT 2026-09-18). 4B consumes their APIs **as those plans define them**, through
one adapter file (`core/air/bending/AirLinks`, Task 2). Execution order is therefore fixed:

| # | Prerequisite | Defined in | What 4B uses | Consumed from task |
|---|---|---|---|---|
| D1 | Plan 1D foundation milestone (F1-F5, T1, FF-P) | merged here as `0d4130c` (1D `04408c3`) | the whole engine below | all |
| D2 | `AirState`, `AirData`, `AirCapability.sync`, `AirBenders` | Plan 4A Tasks 1-2 | attachment score, gliding flag, sync | 2, 26 |
| D3 | `SpiritualAwareness` (band, `cooldownMultiplier`, `regenMultiplier`, `misfires`, `canFlyUnassisted`) | Plan 4A Task 3 | the unreliability band, flight predicate | 1, 2, 26 |
| D4 | `AirChiSampler.multiplier(Player)` | Plan 4A Task 4 (built unwired, R-CHIWIRE) | chi conditions | 7 |
| D5 | `BisonWhistleItem.blow(ServerPlayer,double)`, `FruitPieItem` | Plan 4A Task 5 | Breath of Wind amplify, fruit-pie launch | 10, 16 |
| D6 | `AirClothingHandler.bonusFor(Player).chiRegen()` | Plan 4A Task 6 | chi regen bonus | 7 |
| D7 | `SpiritualAwarenessHandler.carriedUnits/storedUnits(Player)` | Plan 4A Task 7 | flight predicate inputs | 26 |
| D8 | `AirEncounters.onAirAbilityHit(ServerPlayer, LivingEntity)` | Plan 4A Task 9 | "people unused to fighting air" | 4 |
| D9 | `StaffFocus.Stat/Kind/isStaff`, `AirFocus.multiplier/kindFor` | Plan 4A Task 10 | staff/fan focus multipliers, staff-only blades | 2, 22 |
| D10 | `GliderController` sets `AirState.isGliding()` | Plan 4A Task 11 | glide pose hook | 26 |
| D11 | `MasterBrackets.ORDER`, `MasterBrackets.YANGCHEN` | Plan 4C Task 2 | R-BRACKET-TIER check | 27 |
| D12 | `AirTempleHooks.onAirHitsBlock/onAirHitsEntity/onAirScooterActive`, `AirHit`, `WindChimesBlock.ringByAir` | Plan 4C Task 9 (and Task 7/8 behind it) | doors, gates, chimes, incense, straw, airball, invention path | 2, 4, 5, 9, 16, 19, 27 |
| D13 | `AirCueTable` (`AirCue`, `forAbility`), `AirSounds.play` | Plan 4C Task 13 | every air sound (the code-side layering helper) | 2 |
| D14 | Plan 4C Task 14 (the eight hero cues) | Plan 4C | swaps eight cues to hero layers; 4B is unaffected (it names phases, not files) | - |

**If any of D2-D13 is missing on disk at Task 0, stop and ledger "4B blocked: <symbol>"; do not
stub it.** If the executed names differ from the plan text, change `AirLinks` only, and ledger the
difference.

D-1D-NEXT: Plan 1D keeps executing on `phase-1d-fire-abilities` (at writing time `7364dca`: Tasks
3-5 and `FireAbilities`). When master gains it, `git merge master` before the task that touches the
same file: `BenderCapability` (Task 7 - two exact edit forms are given), `Abilities.bootstrap`
(Task 2 - append after `FireAbilities.bootstrap(...)` if present).

---

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. mod_id `avatarbending`, package
  `com.avatarbending`. Never change versions, `build.gradle`, the mixin refmap run properties, the
  playerAnimator patch/JarJar machinery, `CREDITS.txt`, or the SHA-256 pin.
- Worktree `C:\Users\alonl\avatar_wt\phase-4-air`, branch `phase-4-air`. Absolute paths. Never touch
  another worktree.
- **Every Gradle command** runs from the worktree root as
  `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew <args>` (written below in full
  every time). Waiting for the lock is normal; never bypass it. A suddenly-missing dependency jar is
  shared-cache contention: re-run, never edit `build.gradle`.
- **No GUI.** Verification = JUnit + headless GameTests (`runGameTestServer`, **once**, in Task 27,
  per the user's rule) + one `runClient` log check in Task 27.
- **Models:** implementers `sonnet`, explicit; the final whole-branch review and any task failed
  twice `opus`. Never haiku.
- **Purity:** the pure classes listed in the File Structure (`ability/air/AirTuning`,
  `ability/air/AirClips`, everything in `core/air/bending/` except `AirLinks`, `AirDamage`,
  `AirChiRegen`) import nothing from `net.minecraft.*` / `net.minecraftforge.*`.
  `ClientBoundaryTest` must pass after every task. Client code lives only in `client/air/`.
- **Server authority:** clients send intent only (the existing `CBeginChargePacket` /
  `CUseAbilityPacket`). This plan adds **no packets**. Every chi spend, push, edit and effect runs in
  `ServerAbility.execute`, an `AirChannel.tick`, or a construct's server tick.
- **World edits** (CONTROLLER_RULES 6, master spec 5.4, R-WORLD): only through
  `primitive/AirWorldEdit`, which reuses `FireWorldEdit.place/breakBlock` (snapshot -> set -> Forge
  place/break event with the bender as actor -> restore on veto; real hit face; per-cast
  `BlockEditBudget`; block entities and the unbendable list skipped; no drops).
- **Block targeting** (CONTROLLER_RULES 7): anything seeded from a ray uses
  `hit.getBlockPos()` / `hit.getBlockPos().relative(hit.getDirection())`; never
  `BlockPos.containing(hitLocation)`. Volumetric sampling of a swept path or a cone (not a ray hit)
  may use `BlockPos.containing` on interior points; each such call carries a comment saying so.
- **No invented content.** Every id maps to the canon technique in the mapping table; the canon
  name is in the class Javadoc, in `AirTuning.Entry.canon()` and in the lang name. Every gameplay
  number the spec does not give is labelled `CONSTANT:`; every departure is labelled `DEVIATION:`.
- **Merge safety:** shared files get append-style hooks only - `Abilities.java` (1 line),
  `AvatarBending.java` (1 line), `en_us.json` (one contiguous 4B block), `VfxRamp.java` (one appended
  constant), `FireWorldEdit.java` (two `private` modifiers removed, Task 3),
  `AbilityGameTestSupport.java` (containment generalised, Task 5), `BenderCapability.java` (the one
  R-CHIWIRE branch, Task 7). Each is ledgered by the task that makes it. 4B adds **nothing** to
  `sounds.json` and **no** packets to `Net.java`.
- **Tests must be able to fail.** Every JUnit test is run red first (compile failure or a named
  sabotage). Every GameTest names its sabotage in the task; Task 27 applies all of them in one
  sabotage run and records which tests went red.
- Commits add **specific paths** (never `git add -A`; never `build/`, `.gradle/`, `run/`,
  `.superpowers/`) and end with `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` (the
  final review commit, if any, uses `Claude Opus 5.5`). On an identity complaint:
  `git -c user.email=david.bolotnikoff@gmail.com -c user.name=alonl commit ...`.
- **Master moves.** Before Task 0, before Task 7 and before Task 28: `git log --oneline HEAD..master`;
  if it moved, `git merge master`, re-run the build, ledger it.

---

## The real engine this plan builds on (verified on disk, `0d4130c`)

Where the 1D plan text and the real source differ, the source wins; the differences are listed in
"Spec / plan vs real engine deviations" below.

| Type (path under `src/main/java/com/avatarbending/`) | Members used | Line |
|---|---|---|
| `ability/Ability` | `id, element, requiredTier, chiCost, cooldownTicks, translationKey, family, variant` | 10-51 |
| `ability/AbilityVariant` | `PRIMARY, MODIFIER, SHIFT` | 9-10 |
| `ability/ServerAbility` | `void execute(AbilityContext)` | 4-6 |
| `ability/AbilityContext` | `record(ServerPlayer player, BenderState state, float charge, ResourceLocation abilityId)`, `vfx()` | 18-34 |
| `ability/AbilityRegistry` | `register` (family rules), `get`, `familyRoot`, `all`, `resolve`, `chargeId` | 30-153 |
| `ability/Abilities` | `REGISTRY`, `ANIMATIONS`, `bootstrap()` | 8-28 |
| `ability/CastRules` | `check` (NOT_EQUIPPED: only the equipped family casts), `chiCost = chiCost*(1+charge)` | 23-42 |
| `server/AbilityCaster` | `tryCast` - validates, spends chi, **sets cooldown before execute**, opens the cast window, executes, syncs | 25-49 |
| `network/CUseAbilityPacket` | `release(...)`: server charge from `ChargeClock`, clears the stamp, `RECOVER`/fallback `RELEASE` broadcast keyed by the **family root** | 51-79 |
| `network/CBeginChargePacket` | `begin`: stamps `state.stampChargeStart(rootId, server tick)`, broadcasts WINDUP | 53-71 |
| `core/BenderState` | `getElement, getTier, chi(), cooldowns(), chargeStart(), stampChargeStart, clearChargeStart, equip, learn, forceElement, setTier` | 11-96 |
| `core/ChiPool` | `get, spend, refund, tick(float,float)` | 4-52 |
| `core/CooldownTracker` | `set` (replaces), `isReady`, `remaining` | 8-47 |
| `core/ChargeClock` | `MAX_CHARGE_TICKS = 30`, `Start(abilityId, tick)` | 15-37 |
| `core/BenderCapability` | the chi line: `state.chi().tick(0.25f, 1.0f);` | **77** |
| `entity/BendingConstruct` | `spawn(level,type,owner,abilityId,pos,life,beforeAdd)`, `configure`, `owner()`, `isOwner`, `ownerId()`, `abilityId()`, `lifeTicks()`, `vfx()`, `damageOnce(target,struck,dmg,src)` (returns whether the hit LANDED), `onExpire`, `canChangeDimensions=false` | 61-256 |
| `entity/fire/FireProjectileConstruct` | the reference projectile: swept segment + `ProjectileMath`, vehicle-family exclusion, part entities, exact range | 84-403 |
| `primitive/ProjectileMath` | `segmentBoxEntry`, `entityIsNearer`, `blockHitFraction`, `lifeTicksFor`, `stepScale`, `isSpent`, `MISS` | 14-125 |
| `primitive/Targeting` | `raycastEntity`, `raycastBlock`, `lookPoint`, `cone`, `sphere`, `surfacePick`, `tether` | 36-204 |
| `primitive/TargetingMath` | `Vec` (pure vector record) | 23-33 |
| `primitive/HitTracker` | `tryHit(UUID)` | 12-22 |
| `primitive/BlockEditBudget` | `take, spent, remaining, exhausted` | 8-25 |
| `primitive/FireWorldEdit` | `canEdit` (public); `place` (**private**, 217), `breakBlock` (**private**, 267) | 76-301 |
| `ability/VfxSpec` | `builder`, `Emitter.point/line/cone/sphere/ring` + builder setters, `Ribbon(points,width,life,ramp,brightness)`, `Ribbon.anchorTrail`, `Ribbon.arc` | 46-302 |
| `ability/VfxEmitter` / `VfxHandle` | `play`, `start`, `startAnchored`; `update`, `stop`; **10 s idle expiry** - renew every <=100 ticks | 15-33 / 16-28 |
| `primitive/VfxRamp` | `FIRE(0), BLUE_FIRE(1), LIGHTNING(2), SMOKE(3)` - no air ramp | 13-66 |
| `network/ServerVfxEmitter.play` | a spec played while the cast window is open is the **cast start**: its packet carries the **variant's own id** | 73-79 |
| `client/anim/CastAnimations.onCast` | the release clip is `ANIMATIONS.clipFor(<packet ability id>, RELEASE)` | 116-133 |
| `primitive/AnimationBinding` / `AnimationClipSet` | `register(id, clips, strikeSeconds)`; windup+release required, loop/modifier optional | 34-45 / 110-117 |
| `network/AnimationSync.broadcastPhase` | null-connection safe; any phase, any id in `ANIMATIONS` | 37-43 |
| `network/ClientAnimationHandler` | WINDUP / LOOP / RELEASE / RECOVER all play `clipFor(id, phase)` | 47-73 |
| `gametest/AbilityGameTestSupport` | `cast` (real `AbilityCaster.tryCast`), `spawnCaster`, `newDetachedServerPlayer`, `newNetworkedServerPlayer`, `buildFloor`, `containProjectilesOf`, `cullStrays` (FireProjectileConstruct only) | 63-250 |
| `registry/FireEntities` | the per-element `DeferredRegister` pattern (R-MS) | 19-45 |
| `client/ConstructRenderers` | no-op renderer pattern (package-private `NoopRenderer`) | 22-48 |
| `AvatarBending` | constructor hook lines | 17-25 |

---

## Technique mapping (the whole roster)

Columns: id (`avatarbending:` omitted) -> canon (Avatar wiki name) -> family / variant -> tier
(R-BRACKET-TIER applied) -> chi / cooldown (ticks) / channel drain per tick (all `CONSTANT:` - the
spec gives none, ruling R4B-TUNING) -> world effects (R-WORLD) -> animation (pose reference id or
spec brief; clip names in `AirClips`) -> sound (4C `AirCue`s by phase) -> VfxSpec (`AirVfx`).

| id | canon | variant | tier | chi/cd/drain | world | animation | sound | vfx |
|---|---|---|---|---|---|---|---|---|
| **air_blast** | air blast; air punch; thundering gust | PRIMARY | NOVICE | 5/8/0 | gust: extinguish + snow at impact and along path | windup AA-4, release AA-1 | AIR_BLAST_WINDUP/RELEASE/IMPACT | puff, packet flight, impact |
| air_blast_kick | air kick | MODIFIER | NOVICE | 6/12/0 | gust | front snap kick (spec) | same | same, from the foot |
| air_blast_push | air blast, sustained (the temple pipe ring) | SHIFT | NOVICE | 4/40/0.35 | gust; SUSTAINED temple hits (doors) | palms out, sideways walk (spec) | same | gust cone, sustained |
| **air_ball** | air ball; fruit pie launch | PRIMARY | NOVICE | 7/16/0 | gust | hands orbit, body turn (spec; no still) | AIR_BALL_* | ball flight |
| air_ball_levitate | air ball (levitation); fruit pie launch | MODIFIER | NOVICE | 8/30/0 | - | both palms carry (spec) | AIR_BALL_* | ball flight |
| **air_shield** | air shield; cushion the forceful fist | PRIMARY | NOVICE | 8/40/0.1 | - | windup AA-3 / AA-13, forearm sweep | AIR_SHIELD_* | shell, sustained |
| air_shield_stance | stunning stance | MODIFIER | NOVICE | 6/60/0 | - | low double palm (spec) | AIR_SHIELD_IMPACT | packet |
| air_shield_cocoon | air cocoon | SHIFT | **MASTER** (spec "(master)") | 15/200/0 | - | jumping spin, arms wrap then fling (spec) | AIR_SHIELD_* | shell |
| **air_swipe** | air swipe | PRIMARY | NOVICE | 6/14/0 | shear leaves/grass/flowers ("gale slice"), gust | windup AA-5, discus turn | AIR_SWIPE_* | crescent ribbon |
| air_swipe_redirect | air swipe (redirection) | MODIFIER | NOVICE | 7/30/0 | - | catch then sweep (spec) | AIR_SWIPE_RELEASE | puff |
| **air_pull** | air pull / suction | PRIMARY | NOVICE | 5/12/0 | - | palm out, hooking retraction, spin away (spec) | AIR_PULL_* | gust |
| air_pull_augment | air manipulation (augmenting thrown objects) | MODIFIER | NOVICE | 4/20/0 | - | short push (spec) | AIR_PULL_RELEASE | puff |
| air_pull_gather | air pull / suction (several objects) | SHIFT | NOVICE | 6/40/0 | - | both arms gather (spec) | AIR_PULL_RELEASE | ring |
| **wind_run** | enhanced speed / wind run; smooth stride; cannonball | PRIMARY | ADEPT | 8/10/0.15 | - | pitched forward, arms trailing (spec) | WIND_RUN_LOOP/RELEASE | trail, sustained |
| wind_run_wall | wind run (vertical surfaces) | MODIFIER | ADEPT | 8/10/0.2 | - | arms cut down and back (spec) | WIND_RUN_LOOP | trail |
| wind_run_water | wind run (across water) | SHIFT | **MASTER** (spec "(master)") | 12/20/0.3 | - | as wind_run | WIND_RUN_LOOP | trail |
| **air_bomb** | air bomb | PRIMARY | ADEPT | 10/60/0 | gust in radius | crossed-chest fling, one-frame low stance (spec) | AIR_BOMB_WINDUP/IMPACT | ring |
| air_bomb_shockwave | shockwave | MODIFIER | ADEPT | 14/100/0 | gust | leap, drive down (spec) | AIR_BOMB_IMPACT | ring |
| air_bomb_explosion | explosion of air | SHIFT | **MASTER** (spec "(master)") | 20/160/0 | gust | inward to navel, full expansion (spec) | AIR_BOMB_IMPACT | ring |
| **breath_of_wind** | breath of wind | PRIMARY | ADEPT | 6/30/0.25 | jet: extinguish one target; gale: extinguish, snow, **lava/magma -> basalt** (R4B-MAGMA) | **AA-7, both arms raised** (overrides spec, R4B-BREATH-ARMS) | BREATH_OF_WIND_* | gust cone |
| breath_of_wind_amplify | breath of wind (amplifying a whistle or wind chimes) | MODIFIER | ADEPT | 4/100/0 | - | hand to mouth (spec) | BREATH_OF_WIND_RELEASE | puff |
| breath_of_wind_twisting | twisting wind | SHIFT | ADEPT | 12/120/0 | - | head back, forward snap (spec, Yangchen) | BREATH_OF_WIND_RELEASE | rings |
| **directed_funnel** | directed funnel | PRIMARY | ADEPT | 10/100/0 | - | AA-6 | DIRECTED_FUNNEL_* | funnel, sustained |
| directed_funnel_aim | directed funnel (steering the mouth) | MODIFIER | ADEPT | 2/10/0 | - | AA-6 re-point | DIRECTED_FUNNEL_RELEASE | puff |
| directed_funnel_returning | returning wind | SHIFT | ADEPT | 14/160/0 | - | circle race, stop dead arms up (spec) | DIRECTED_FUNNEL_LOOP | shell |
| **aircupressure** | aircupressure (Tagah) | PRIMARY | ADEPT | 6/20/0 | - | two-finger twirl and flick (spec; no still) | AIRCUPRESSURE_* | bullet flight |
| aircupressure_catch | aircupressure (catch and redirect, canon counter) | MODIFIER | ADEPT | 3/30/0 | - | open catching palm (spec) | AIRCUPRESSURE_IMPACT | puff |
| **air_scooter** | air scooter | PRIMARY | ADEPT (R-BRACKET-TIER) | 10/60/0.2 | - | adult standing ride, counter-rotation (spec) | AIR_SCOOTER_* | sphere, sustained |
| air_scooter_passenger | air scooter (carrying a passenger) | MODIFIER | ADEPT | 14/100/0.3 | - | as air_scooter | AIR_SCOOTER_LOOP | sphere |
| air_scooter_wheel | air wheel (Tenzin) | SHIFT | ADEPT | 16/120/0.35 | **cut `air_cuttable`** ahead (cap 24) | arms crossed inside the sphere (spec) | AIR_SCOOTER_LOOP | shell |
| **air_spout** | air spout | PRIMARY | ADEPT (R-BRACKET-TIER) | 12/100/0.3 | gust under the column | AA-8 / spec spiral; hover idle AA-9 | AIR_SPOUT_* | column, sustained |
| air_spout_levitation | levitation (cloud board) | MODIFIER | ADEPT | 12/100/0.3 | - | surfer stance (spec, Gyatso) | AIR_SPOUT_LOOP | cloud trail |
| air_spout_cloud | cloudbending / cloud manipulation | SHIFT | ADEPT | 16/300/0 | none (the cloud is an entity, not a block) | palms press down (spec) | AIR_SPOUT_WINDUP | cloud |
| **tornado** | tornado (ranged), air vortex (held) | PRIMARY | ADEPT (R-BRACKET-TIER) | 18/160/0 | gust at the base | AA-2 mid-air roundhouse | TORNADO_* | column, sustained |
| tornado_ride | tornado (riding, Wulong Forest) | MODIFIER | ADEPT | 16/160/0.4 | - | tight standing spin (spec) | TORNADO_LOOP | column |
| tornado_merge | hurricanes (merged tornado) | SHIFT | ADEPT | 24/240/0 | gust | AA-2 | TORNADO_* | column |
| **air_blades** | air blades | PRIMARY | ADEPT (R-BRACKET-TIER) | 9/24/0 | **cut `air_cuttable`** (1 + 4*charge blocks), shear | knife-hand drop, no follow-through (spec) | AIR_BLADES_* | blade flight |
| air_blades_staff | air blades (staff crescent) | MODIFIER | ADEPT | 10/24/0 | cut a 3-wide row | two-handed reaping arc (spec) | AIR_BLADES_* | blade flight |
| **concussive_wake** | concussive wake | PRIMARY | ADEPT (R-BRACKET-TIER) | 14/80/0 | gust along the path | Bagua circle walk [R] 4.2 / AA-12, double-palm thrust | CONCUSSIVE_WAKE_PULSE/RELEASE | wake flight |
| concussive_wake_wide | concussive wake (shorter, wider) | MODIFIER | ADEPT | 14/80/0 | gust | as above, wide palms | CONCUSSIVE_WAKE_RELEASE | wake flight |
| **spiritual_projection** | spiritual projection (Mangal, Jinora) | PRIMARY | ADEPT (R-BRACKET-TIER) | 20/400/0.2 | - | AA-10 / AA-11 seated, no motion | SPIRITUAL_PROJECTION_LOOP/RELEASE | wisp, sustained |
| spiritual_projection_seek | spiritual projection (seeking a bond) | MODIFIER | ADEPT | 24/400/0.2 | - | as above | same | same |
| **yangchen_suffocation** | suffocation, Yangchen's non-lethal use (R-SUFFOCATE) | PRIMARY | **MASTER** | 25/600/0.4, +15 attachment | - | none in canon; Bagua palm, inferred [I] | YANGCHEN_SUFFOCATION_* | head sphere |
| (flight) | unassisted flight (Laghima, Zaheer; R-FLIGHT) | passive, not a scroll | all 36 tiers + zero attachment | free | - | AA-9 hover | - | - |
| (glide pose) | airbender staff flight (4A's glider) | passive pose hook | - | - | - | hanging pose (spec 3 "Flight") | - | - |

17 families, 43 ids: 3+2+3+2+3 (Novice) + 3+3+3+3+2 (Adept) + 3+3+3+2+2+2 (bracket) + 1 (Yangchen).

**Deferred, not planned** (recorded so nobody builds them by accident):
- Air-surfing on the open glider and windsurfing (spec 3) - R-SURF.
- Era-of-Raava garb (spec 6) - R-SURF.
- Flying bison, Bonding Day, bison polo, the bonded-bison target of Spiritual Projection's R -
  R-BISON (the bond is a vanilla team / own tamed animal until Phase 5, R4B-BOND).
- Lethal suffocation and the vacuum / airless void - R-SUFFOCATE.
- The wingsuit - spec 3 "out of era ... not planned".
- The static vortex "soundproofs its interior" - R4B-VORTEX-SOUNDPROOF.
- Hypersensitivity telegraphing of air constructs (4A detects vanilla projectiles only) - 4A's
  passive; a Phase 5 follow-up.

---

## Rulings

Ruling: R4B-PREREQ 4B executes only after 4A Tasks 1-11 and 4C Tasks 2, 3, 7-9, 13 are merged on
`phase-4-air`; every 4A/4C name goes through `core/air/bending/AirLinks` - two plans are unexecuted
and their names may drift - cost if wrong: 4B waits; one-file fix if names drift.
Ruling: R4B-TUNING every chi cost, cooldown, drain, range, radius and duration is a `CONSTANT:` in
`AirTuning` or the family class - the air spec gives no numbers; air is "highest floor, lowest
ceiling" so basics are cheap (Fire Fists is 6/8) and channels pay per tick - cost if wrong: retune.
Ruling: R4B-TECHNIQUE one generic `AirTechnique` (roster row + body lambda) registered per id, not
43 classes - ruling R-A's reason (types referenced from `ability/Abilities`) does not apply because
registration happens inside `ability/air` - cost if wrong: none functional.
Ruling: R4B-SPIRIT-WIRING R-SPIRIT is wired inside `AirTechnique.execute`, after `AbilityCaster`
spent chi and set the cooldown: the cooldown is re-set to `base * cooldownMultiplier` (never below
base) and a charged cast may misfire (chi and cooldown stay spent: "weakened and unreliable") - no
engine edit needed - cost if wrong: misfire feels harsh; constants only.
Ruling: R4B-CHIWIRE the R-CHIWIRE line becomes one AIR branch calling `AirChiRegen.tickRegen`
(conditions x unreliability band x clothing, sampled every 10 ticks like 1D's `FireChiSampler`);
Task 7 gives the exact edit for both the current line 77 and 1D's later `if (FIRE) ... else` form -
cost if wrong: one-line merge fix.
Ruling: R4B-CHANNEL the engine casts on release only, so "hold to maintain" becomes: release starts
an `AirChannel` that ends on max duration, chi out, a new BEND press of the same family (except
Wind Run, whose recast is the cannonball), a fresh sneak press (movement channels), death, logout,
dimension change or element change; a re-press end sets a `RELEASE_GUARD_TICKS` cooldown on the
family so the release of that same press cannot recast - cost if wrong: input feel only.
Ruling: R4B-FLOAT hovering uses a transient `ForgeMod.ENTITY_GRAVITY` modifier (verified synced and
read by `LivingEntity.travel`; transient so never saved) and the vanilla anti-flying-kick exemption
`Abilities.mayfly`, granted ref-counted per reason and only revoked if 4B turned it on; creative and
spectator players are never touched - `ServerGamePacketListenerImpl` kicks a floating player after
80 ticks unless mayfly/levitation (verified bytecode) - cost if wrong: a hovering player can toggle
creative-style flight for the hover's duration.
Ruling: R4B-ANIM every cast emits at least one cast-moment VfxSpec through `ctx.vfx().play` (the
`castPuff`, played last; extra cast-moment specs are de-duplicated by 1C's `ReleaseDedupe`) so the
release clip is looked up under the **variant's** id; every one of the 43 ids
registers its own `AnimationClipSet`; channel release clips loop and every channel end broadcasts
`RECOVER`; strike delay is 0 everywhere (projectile parity with Fire Fists, R29) - cost if wrong:
clips start a few ticks early.
Ruling: R4B-BREATH-ARMS pose reference section 6 item 5 / AA-7: in the show Aang raises BOTH ARMS on
the Breath of Wind inhale; the clips apply that and override the air spec's "zero arm motion"
wording. Mechanics are unchanged (the spec's reason, working while the arms are bound, has no
arm-binding mechanic in this mod yet) - cost if wrong: re-key two clips.
Ruling: R4B-MAGMA the Breath of Wind gale turns lava (source or flowing) and magma blocks in its cone
into basalt, cap 9 per cast - the spec's ability 8 text names "cools magma into solid rock"; R-WORLD's
list omitted it; basalt is vanilla's own cooled-lava rock (the basalt generator) - cost if wrong:
delete one call.
Ruling: R4B-CUTTABLE `data/avatarbending/tags/blocks/air_cuttable.json` = logs, planks, leaves,
wooden slabs/stairs/fences, saplings, small and tall flowers, grass, tall grass, ferns, dead bush,
vine, and the soft stones stone, cobblestone, mossy cobblestone, sandstone, red sandstone, granite,
diorite, andesite, calcite, tuff - spec "cuts stone or timber" + R-WORLD - cost if wrong: tag edit.
Ruling: R4B-RAMP `VfxRamp.AIR` appended with wire id **10** (fire owns 0-3; 4-9 are left to water and
earth so three plans cannot collide on an id) - cost if wrong: renumber one constant.
Ruling: R4B-ENTITIES 4B's construct types live in `registry/AirAbilityEntities` with their own
`DeferredRegister` - Plan 4C already owns `registry/AirEntities` - cost if wrong: none.
Ruling: R4B-WORLDEDIT-ACCESS `FireWorldEdit.place` and `.breakBlock` lose their `private` modifier
(package-private) so `primitive/AirWorldEdit` reuses the exact capture/event/restore routine instead
of copying it - smallest possible change to a 1D-owned file - cost if wrong: one merge conflict line.
Ruling: R4B-CONTAIN `AbilityGameTestSupport.cullStrays` is generalised from
`FireProjectileConstruct` to `BendingConstruct` so air currents, vortices and spirits stay in their
own test volume (milestone review M2) - cost if wrong: none.
Ruling: R4B-SPIRAL 4C's straw exercise asks which techniques are spiral: SPIRAL = air ball, air
shield, directed funnel (and returning wind), tornado (all three), air scooter (all three), air
spout; SUSTAINED = air_blast_push only (the door pipes, spec 5); every other air hit is GUST - spec
4 "only spiral adaptation works" - cost if wrong: a classification edit.
Ruling: R4B-DEFLECT deflection and return: vanilla `Projectile`s are reflected or returned (and
re-owned); another bender's `AirProjectileConstruct` is redirected; any other `BendingConstruct`
(a fireball) is dispersed (discarded) because its params are immutable - cost if wrong: fire
constructs need a redirect API later.
Ruling: R4B-PIE Air Ball's R with a 4A fruit pie in the off hand launches one pie inside the ball,
harmless (spec 8 "Air Ball's R input throws one"; canon fruit pie launch) - cost if wrong: none.
Ruling: R4B-CANNONBALL Wind Run's "double-tap" (a fourth input the engine does not have) = casting
Wind Run again while it runs - cost if wrong: input mapping only.
Ruling: R4B-LEVITATE-SMALL "a small entity or item" = bounding box at most 1x1 block and never a
player - spec wording - cost if wrong: constant.
Ruling: R4B-PASSENGER the scooter passenger is carried by per-tick teleport, not by riding
(`BendingConstruct` is not a vehicle; a player-ridden custom vehicle needs client physics) - cost
if wrong: passenger jitter under lag.
Ruling: R4B-PROJECTION the spirit is a no-physics construct with a synced owner; the owner's client
switches its camera to it (`Minecraft.setCameraEntity`, verified) while the body stays put because
`LocalPlayer` ignores movement input when it is not the camera; `ServerPlayer.setCamera` is rejected
because its `tick` drags the body to the camera (verified bytecode) - cost if wrong: client-only fix.
Ruling: R4B-BOND "someone you share a strong bond with" = a player on the bender's vanilla team
(`isAlliedTo`) or a tamed animal the bender owns; the bonded bison is R-BISON - cost if wrong: one
predicate.
Ruling: R4B-VORTEX-SOUNDPROOF the static vortex's "soundproofs its interior" is deferred: there is
no server-side per-region sound suppression without a client sound mixin - DEVIATION, labelled -
cost if wrong: a client hook later.
Ruling: R4B-MERGE "with other airbenders nearby" = other players whose element is AIR within 8
blocks; alone, the shift cast is an ordinary ranged tornado - cost if wrong: constant.
Ruling: R4B-YANGCHEN daze only: nausea, slowness, weakness, and for mobs a navigation stop and target
reset; never damage, never `setAirSupply` (an emptied air supply drowns under water, which would
kill); +15 attachment on every cast (R-SUFFOCATE "heavy attachment cost") - cost if wrong: constants.
Ruling: R4B-FLIGHT unassisted flight = a 4B mayfly grant while `SpiritualAwareness.canFlyUnassisted`
holds, checked every second and again on every item pickup (spec: switches off the instant a
valuable is picked up); no chi drain (spec gives none) - cost if wrong: add a drain.
Ruling: R4B-POSES the glide (4A's glider, R-ANIM leg pose handed to 4B) and flight poses are bound
under the pseudo ids `avatarbending:air_glide` / `avatarbending:air_flight` in `ANIMATIONS` only
(not in `REGISTRY`) and driven by LOOP/RECOVER broadcasts on state transitions - cost if wrong: a
late-joining viewer misses a pose until the next transition.
Ruling: R4B-LAPS Concussive Wake's power comes from laps actually walked during the hold
(`LapCounter` on real movement, 3 laps = full), not from `ChargeClock` (which saturates at 1.5 s, far
shorter than a lap) - spec "charge scales with laps" - cost if wrong: constant.
Ruling: R4B-HOLD tornado charge >= 0.6 is the static vortex; breath charge >= 0.6 is the gale;
air blast charge >= 0.5 is the heavy pulse; scooter charge >= 0.5 while standing still is the
levitate-in-place - the spec's "hold" inputs - cost if wrong: constants.
Ruling: R4B-AIRDAMAGE air damage is the data-driven type `avatarbending:air_bending`, not in
`is_fire` or `is_projectile`, always with the bender as causing entity (kill credit feeds 4A's
attachment) - mirrors 1D Amendment 1 - cost if wrong: data file edit.
Ruling: R4B-STAFF-FALLBACK `air_blades_staff` without an airbender staff or mechanist's glider in
hand casts the ordinary blade (chi is already spent by the caster) - cost if wrong: none.
Ruling: R4B-STANCE stunning stance arms a 3 s window: the next hit from a living attacker is halved
and an air packet returns at the attacker - spec "after taking a hit, keep stance and momentum and
return the blast" - cost if wrong: constants.
Ruling: R4B-COCOON the cocoon negates every damage source except `bypasses_invulnerability` for 1.5 s
- spec "brief full negation" - cost if wrong: constant.
Ruling: R4B-FUNNEL-ONE one funnel per bender; a new one replaces the old - cost if wrong: none.
Ruling: R4B-AMPLIFY an amplified bison whistle reaches 96 blocks (2x 4A's `CALL_RANGE` 48); without a
whistle in hand the breath rings every wind chime within 12 blocks - spec 7 "Amplified by Breath of
Wind (Aang whistling across Ba Sing Se)" - cost if wrong: constant.
Ruling: R4B-GT-ONCE GameTests are written with each task and executed only in Task 27's single
batch phase: one green run, two sabotage runs (local sabotages, then engine sabotages, so a shared
break cannot mask a test), one green run after restoring - user rule (one runGameTestServer batch at
the end) - cost if wrong: late discovery of a broken GameTest.
Ruling: R4B-STRIKE0 every air clip registers strike seconds 0 - see R4B-ANIM - cost if wrong: none.

---

## Spec / plan vs real engine deviations found while planning

1. The 1D plan's `AbilityContext(player, state, charge)` is a 4-field record with `abilityId` and
   `vfx()` in the real code.
2. The 1D plan's `ModEntities` does not exist: per-element `FireEntities` (R-MS). 4B mirrors it as
   `AirAbilityEntities`.
3. The 1D plan registers variants as unrelated ids; the real engine has the family model
   (`family()`, `variant()`, `AbilityRegistry.resolve`, learned set holds roots only,
   `CastRules` NOT_EQUIPPED). The spec's inputs map to PRIMARY (tap/hold), MODIFIER (R), SHIFT.
   **The engine has three slots per family; the spec lists a fourth input for Wind Run
   (double-tap) and a separate "hold" for Air Scooter and Tornado** - folded per R4B-CANNONBALL and
   R4B-HOLD.
4. The engine casts on release only; the spec's "L hold ... as long as it is maintained" becomes a
   channel (R4B-CHANNEL).
5. Charge saturates at 30 ticks (`ChargeClock`); Concussive Wake's laps cannot fit in 1.5 s
   (R4B-LAPS).
6. `AbilityCaster` sets the cooldown before `execute`; 4B re-sets it inside `execute`
   (R4B-SPIRIT-WIRING) rather than editing the caster.
7. `FireWorldEdit.place/breakBlock` are private; the 1D plan text showed them public
   (R4B-WORLDEDIT-ACCESS).
8. The 1D plan said vanilla particles; the real engine has the generic `VfxSpec` with sustained,
   anchored and construct emitters, but **no air ramp** and only the flame sprite honours ramps:
   4B appends `VfxRamp.AIR` (R4B-RAMP) and uses vanilla `minecraft:cloud` / `minecraft:poof` for
   particles, the AIR ramp for wisps and ribbons.
9. The real release clip is chosen by the packet's ability id (the variant), the fallback by the
   family root - every variant needs its own binding and a cast-moment spec (R4B-ANIM).
10. The real chi line on this branch is still the plain `state.chi().tick(0.25f, 1.0f)` at
    `BenderCapability:77`; 1D's `if (FIRE)` form exists only on `phase-1d-fire-abilities`
    (`7af6a44`). Task 7 handles both.
11. `AbilityGameTestSupport` contains only `FireProjectileConstruct`s (R4B-CONTAIN).
12. `ServerPlayer.setCamera` teleports the player to the camera and `ServerPlayer.tick` keeps
    moving the body there (verified) - unusable for an out-of-body projection (R4B-PROJECTION).
13. A floating survival player is kicked after 80 ticks unless `mayfly` or Levitation (verified) -
    every hover needs R4B-FLOAT.
14. Spec vs pose reference: Breath of Wind arms (R4B-BREATH-ARMS).
15. Spec vs R-WORLD: magma cooling (R4B-MAGMA).
16. Detached GameTest players are never ticked by the level, so `PlayerTickEvent` never fires for
    them: every per-tick air rule exposes a `public static` seam the listener calls and the tests
    drive (`AirChannels.tickPlayer`, `AirGuard.adjust`, `AirFlight.evaluate`); their
    `spawnInvulnerableTime` is never decremented (private, 60), so no GameTest relies on hurting the
    caster through `hurt()`.

---

## Verify before coding (done by the planner; each implementer re-checks the rows of its task)

Tool: `"/c/Program Files/Java/jdk-17/bin/javap" -cp <jar> <class>` against
`C:/Users/alonl/.gradle/caches/forge_gradle/minecraft_user_repo/net/minecraftforge/forge/1.20.1-47.4.23_mapped_official_1.20.1/forge-1.20.1-47.4.23_mapped_official_1.20.1.jar`
(official names) and `.gradle/patched-libs/player-animation-lib-forge-patched-1.0.2-rc1-1.20.jar`;
SRG names in `build/createMcpToSrg/output.tsrg`. Forge sources:
`C:\Users\alonl\.gradle\caches\forge_gradle\maven_downloader\net\minecraftforge\forge\1.20.1-47.4.23\forge-1.20.1-47.4.23-sources.jar`.
No reflection on Minecraft members is used anywhere in this plan.

| API | Verified | Task |
|---|---|---|
| `Minecraft.setCameraEntity(Entity)`, `getCameraEntity()`; `ClientLevel.entitiesForRendering()` | javap | 24 |
| `ServerPlayer.setCamera` teleports to camera; `ServerPlayer.tick` `absMoveTo`s to the camera | javap -c (tick offsets 82-150) | 24 (rejected) |
| `ServerGamePacketListenerImpl` floating kick: `!isFlightAllowed && !mayfly && !hasEffect(LEVITATION) && noBlocksAround` for > 80 ticks | javap -c (offsets 1014-1117, 133-215) | 6 |
| `ForgeMod.ENTITY_GRAVITY` (`setSyncable(true)`, read in `LivingEntity.travel`), `ForgeMod.STEP_HEIGHT_ADDITION` | javap -c | 6 |
| `AttributeInstance.addTransientModifier/removeModifier(UUID)/getModifier(UUID)`; `AttributeModifier(UUID,String,double,Operation)`; `Operation.ADDITION/MULTIPLY_TOTAL`; `Attributes.MOVEMENT_SPEED/KNOCKBACK_RESISTANCE`; `LivingEntity.getAttributeValue(Attribute)` | javap | 4, 6 |
| `Player.getAbilities()`, `Abilities.mayfly/flying`, `Player.onUpdateAbilities()` (null-connection safe in `ServerPlayer`) | javap, javap -c | 6, 26 |
| `Entity.hurtMarked, hasImpulse, noPhysics, fallDistance, horizontalCollision` (public fields), `setDeltaMovement`, `push`, `setPos(Vec3)`, `resetFallDistance`, `isShiftKeyDown`, `onGround()`, `setOnGround`, `isInWater`, `isUnderWater`, `getBbWidth/Height`, `isAlliedTo`, `isPassengerOfSameVehicle`, `getRootVehicle`, `canBeCollidedWith`, `canCollideWith`, `teleportTo(double,double,double)`, `tickCount` | javap | 4-26 |
| `ServerGamePacketListenerImpl.teleport(double,double,double,float,float)`; `ServerPlayer.server` (public final) | javap | 19 |
| `LivingEntity.addEffect, removeEffect, hasEffect, setHealth, hasLineOfSight`; `MobEffects.CONFUSION, MOVEMENT_SLOWDOWN, WEAKNESS, LEVITATION, SLOW_FALLING`; `Mob.getNavigation, setTarget` | javap | 9-25 |
| `Projectile.getOwner/setOwner`; `AbstractHurtingProjectile.xPower/yPower/zPower` (public) | javap | 4 |
| `ItemEntity(Level,double,double,double,ItemStack)`, `setPickUpDelay`, `getItem` | javap | 10 |
| `SnowLayerBlock.LAYERS`; `BlockStateProperties.LIT`; `BlockTags.LEAVES, SMALL_FLOWERS, TALL_FLOWERS, CANDLES, CANDLE_CAKES, CAMPFIRES, FIRE`; `Blocks.GRASS, TALL_GRASS, FERN, LARGE_FERN, DEAD_BUSH, VINE, LAVA, MAGMA_BLOCK, BASALT, SNOW, CAMPFIRE, CANDLE, OAK_LOG` | javap | 3 |
| Block-tag folder is `data/<ns>/tags/blocks/` (plural) in 1.20.1; vanilla `logs, planks, leaves, wooden_slabs, wooden_stairs, wooden_fences, saplings, small_flowers, tall_flowers` exist | `client-extra.jar` listing | 3 |
| `TagKey.create(ResourceKey,ResourceLocation)`, `Registries.BLOCK`, `BlockState.is(TagKey)`, `FluidState.is(TagKey)` | javap | 3 |
| `SynchedEntityData.defineId(Class,EntityDataSerializer)`, `define/get/set`, `EntityDataSerializers.OPTIONAL_UUID`; `Entity.entityData` (protected) | javap | 24 |
| `ServerLevel.getEntity(UUID)`; `TamableAnimal.isOwnedBy(LivingEntity)` | javap | 5, 24 |
| `DamageSource.getEntity/getDirectEntity/is(TagKey)`; `DamageTypeTags.BYPASSES_INVULNERABILITY, IS_PROJECTILE` | javap | 11 |
| `LivingHurtEvent.getAmount/setAmount`; `LivingAttackEvent` (cancelable); `TickEvent.PlayerTickEvent(Phase, Player)`; `PlayerEvent.PlayerLoggedOutEvent`, `PlayerChangedDimensionEvent`, `ItemPickupEvent`; `LivingDeathEvent` | javap | 6, 11, 26 |
| `GameTestHelper.onEachTick, runAtTickTime, succeedWhen, getTick, absolutePos, absoluteVec, spawn, spawnWithNoFreeWill, setBlock` | javap | all GameTests |
| `ParticleTypes.CLOUD`, `POOF` are `SimpleParticleType` (motion = velocity, not colour) | javap | 4 |
| `Vec3.atCenterOf(Vec3i)`, `Vec3.directionFromRotation(float,float)`, `Vec3.multiply(double,double,double)` | javap | 2, 5 |
| playerAnimator body bone: `PlayerRendererMixin.applyBodyTransforms` = translate(pos+0.7), rotate `Axis.ZP`(Z), `Axis.YP`(Y), `Axis.XP`(X), translate(-0.7) - SRG `f_252403_`=ZP, `f_252436_`=YP, `f_252529_`=XP (`output.tsrg` 4728-4732); loader negates body X and Y (see `FireFistsAnimation` javadoc). Derived: **JSON body rotation X = +degrees leans the whole player FORWARD** (setupRotations leaves local +Z pointing backward) | javap -c | 8 |
| `KeyframeAnimation.isInfinite()`, `endTick`; `AnimationSerializing.deserializeAnimation(InputStream)` | used by `FireFistsClipDriftTest` | 8 |

---

## File Structure

All Java under `src/main/java/com/avatarbending/`, tests mirror under `src/test/java/...`,
resources under `src/main/resources/`.

| File | Responsibility | Pure | Task |
|---|---|---|---|
| `ability/air/AirTuning.java` | the 43-row roster (id, family, variant, tier, chi, cooldown, drain, name, canon) | yes | 1 |
| `ability/air/AirClips.java` | id -> `AnimationClipSet`; the looping-clip set; glide/flight pseudo ids | yes | 1 |
| `core/air/bending/AirCastGate.java` | R-SPIRIT outputs for a cast and for regen | yes | 1 |
| `core/air/bending/AirLinks.java` | the only 4A/4C adapter | no | 2 |
| `core/air/bending/AirDamage.java` + `data/avatarbending/damage_type/air_bending.json` | air damage source | no | 2 |
| `ability/air/AirTechnique.java`, `AirCast.java`, `AirAbilities.java` | generic ability, cast helper, registration hook | no | 2 |
| `primitive/AirWorldEdit.java` + `data/avatarbending/tags/blocks/air_cuttable.json` | air's vetoable edits | no | 3 |
| `core/air/bending/PushMath.java`, `ConeSampler.java` | push / deflect / swirl vectors; cone sample points | yes | 4 |
| `ability/air/AirForce.java`, `ability/air/AirVfx.java` | apply pushes; air VfxSpecs | no | 4 |
| `entity/air/AirProjectileConstruct.java`, `registry/AirAbilityEntities.java`, `client/air/AirConstructRenderers.java` | the travelling air current | no | 5 |
| `core/air/bending/ChannelRules.java`, `FloatGrants.java`, `LapCounter.java`, `WakePower.java`, `HoverMath.java`, `ProjectionMath.java` | channel end rules, mayfly bookkeeping, laps, spout height control, spirit leash | yes | 6 |
| `ability/air/AirChannel.java`, `AirChannels.java`, `AirMotion.java` | channel runtime, player motion helpers | no | 6 |
| `core/air/bending/AirChiRegen.java` | R-CHIWIRE regen | no | 7 |
| `build_scripts/air/gen_air_clips.py`, `assets/avatarbending/player_animation/air_*.json` (66) | clips from the pose reference | - | 8 |
| `ability/air/AirBlast.java` ... `YangchenSuffocation.java` (17) | family bodies | no | 9-25 |
| `ability/air/AirGuard.java` | LivingHurt/LivingAttack seams (shield, stance, cocoon, projection) | no | 11 |
| `entity/air/AirFunnelConstruct.java` | the funnel cannon | no | 17 |
| `entity/air/CloudPlatformConstruct.java` | the standable cloud | no | 20 |
| `entity/air/AirVortexConstruct.java` | travelling / static tornado | no | 21 |
| `entity/air/SpiritProjectionConstruct.java`, `client/air/SpiritCameraHandler.java` | the projected spirit and its camera | no | 24 |
| `ability/air/AirFlight.java` | R-FLIGHT grant; glide/flight pose hooks | no | 26 |
| `gametest/air/AirAbilityTestSupport.java`, `gametest/air/Air*GameTests.java` | GameTests | no | 5-27 |
| `ability/Abilities.java`, `AvatarBending.java`, `lang/en_us.json`, `primitive/VfxRamp.java`, `primitive/FireWorldEdit.java`, `gametest/AbilityGameTestSupport.java`, `core/BenderCapability.java` | append-style hooks (ledgered) | - | 2-7 |

Task ordering and review batches: **foundation** Tasks 0-8 -> one sonnet review of the
foundation; **Batch A** 9-11, **B** 12-14, **C** 15-17, **D** 18-20, **E** 21-23, **F** 24-26,
each followed by one sonnet review of the batch; **integration** 27; **whole-branch review** 28
(opus).

---
## Task 0: Pre-flight - prerequisites, master, ledger

**Files:** none (ledger only: `.superpowers/sdd/phase-4/progress.md`, never committed).

- [ ] **Step 1: Read the rules and this plan's Rulings.** `C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md`.

- [ ] **Step 2: Master and 1D state**

```bash
cd /c/Users/alonl/avatar_wt/phase-4-air
git status --short
git log --oneline -1 && git log --oneline HEAD..master | head -20
grep -n 'chi().tick\|FireChiSampler\|Element.AIR' src/main/java/com/avatarbending/core/BenderCapability.java
grep -n 'FireAbilities\|AirAbilities' src/main/java/com/avatarbending/ability/Abilities.java
```

If master moved: `git merge master`, then
`python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain` (expect
BUILD SUCCESSFUL) and ledger it. Record which chi-line form is present (plain line 77, or 1D's
`if (state.getElement() == Element.FIRE)` form) - Task 7 needs it.

- [ ] **Step 3: Prerequisite symbols (D2-D13).** Every line must print `ok` / a match:

```bash
cd /c/Users/alonl/avatar_wt/phase-4-air/src/main/java/com/avatarbending
for f in core/air/AirData.java core/air/AirState.java core/air/AirCapability.java \
         core/air/SpiritualAwareness.java core/air/SpiritualAwarenessHandler.java \
         core/air/AirChiSampler.java core/air/AirClothingHandler.java core/air/StaffFocus.java \
         item/air/AirFocus.java core/air/AirEncounters.java item/air/BisonWhistleItem.java \
         item/air/FruitPieItem.java world/air/AirTempleHooks.java block/air/WindChimesBlock.java \
         registry/AirSounds.java core/air/sound/AirCueTable.java core/air/temple/MasterBrackets.java; do
  test -f "$f" && echo "ok $f" || echo "MISSING $f"; done
grep -n 'public static boolean onAirHitsBlock\|public static boolean onAirHitsEntity\|public static boolean onAirScooterActive\|enum AirHit' world/air/AirTempleHooks.java
grep -n 'public static void play(Level' registry/AirSounds.java
grep -n 'public static List<AirCue> forAbility\|ABILITY_PATHS' core/air/sound/AirCueTable.java
grep -n 'public static float multiplier(LivingEntity\|public static StaffFocus.Kind kindFor' item/air/AirFocus.java
grep -n 'public static boolean isStaff\|enum Stat' core/air/StaffFocus.java
grep -n 'public static boolean onAirAbilityHit' core/air/AirEncounters.java
grep -n 'public static int blow(ServerPlayer' item/air/BisonWhistleItem.java
grep -n 'public static int carriedUnits\|public static int storedUnits' core/air/SpiritualAwarenessHandler.java
grep -n 'bonusFor' core/air/AirClothingHandler.java
grep -n 'public static void sync(ServerPlayer' core/air/AirCapability.java
grep -n 'public static float multiplier(Player' core/air/AirChiSampler.java
grep -n 'cooldownMultiplier\|regenMultiplier\|public static boolean misfires\|canFlyUnassisted(AirState' core/air/SpiritualAwareness.java
grep -n 'getAttachment\|setAttachment\|isGliding' core/air/AirState.java
grep -n 'public static boolean ringByAir' block/air/WindChimesBlock.java
grep -n 'ORDER\|YANGCHEN' core/air/temple/MasterBrackets.java
```

Any `MISSING` or empty grep: **stop**, ledger `4B blocked: <symbol> (D<n>)`, report to the
controller. Do not stub a missing prerequisite. A symbol present under a different name: record the
real name in the ledger; Task 2 writes it into `AirLinks` instead of the planned one.

- [ ] **Step 4: Baseline build** - `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`.
Expected: BUILD SUCCESSFUL. Record the unit-test count in the ledger.

- [ ] **Step 5: Ledger** - append `4B Task 0: prerequisites ok (list), chi-line form <plain|1D>, base <hash>, unit <n>`.

---

## Task 1: The pure roster - `AirTuning`, `AirClips`, `AirCastGate`

**Files:**
- Create: `src/main/java/com/avatarbending/ability/air/AirTuning.java`
- Create: `src/main/java/com/avatarbending/ability/air/AirClips.java`
- Create: `src/main/java/com/avatarbending/core/air/bending/AirCastGate.java`
- Test: `src/test/java/com/avatarbending/ability/air/AirTuningTest.java`
- Test: `src/test/java/com/avatarbending/ability/air/AirClipsTest.java`
- Test: `src/test/java/com/avatarbending/core/air/bending/AirCastGateTest.java`

**Interfaces:**
- Consumes: `ability.AbilityVariant`, `core.MasteryTier`, `primitive.AnimationClipSet` (all pure);
  4A's pure `core.air.SpiritualAwareness` (D3; the one 4A type pure 4B logic calls directly).
- Produces: `AirTuning.Entry(id, family, variant, tier, chi, cooldown, drainPerTick, name, canon)`,
  `AirTuning.ROSTER`, `of(id)`, `roots()`; `AirClips.of(id)`, `all()`, `clipNames()`, `LOOPING`,
  `GLIDE_POSE`, `FLIGHT_POSE`; `AirCastGate.cooldownTicks`, `misfires`, `regenMultiplier`.

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/ability/air/AirTuningTest.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AirTuningTest {
    /** Air spec section 2, in table order, plus Yangchen's (R-SUFFOCATE). */
    static final List<String> FAMILIES = List.of(
            "air_blast", "air_ball", "air_shield", "air_swipe", "air_pull",
            "wind_run", "air_bomb", "breath_of_wind", "directed_funnel", "aircupressure",
            "air_scooter", "air_spout", "tornado", "air_blades", "concussive_wake", "spiritual_projection",
            "yangchen_suffocation");

    @Test
    void theRosterIsSeventeenFamiliesAndFortyThreeIds() {
        assertEquals(43, AirTuning.ROSTER.size());
        Set<String> ids = new HashSet<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) assertTrue(ids.add(e.id()), "duplicate " + e.id());
        assertEquals(FAMILIES.stream().map(f -> AirTuning.NS + f).toList(),
                AirTuning.roots().stream().map(AirTuning.Entry::id).toList(),
                "family roots in spec order");
    }

    @Test
    void everyVariantHangsOffAnEarlierRootWithOneSlotEach() {
        Map<String, AirTuning.Entry> seen = new HashMap<>();
        Map<String, Set<AbilityVariant>> slots = new HashMap<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            if (e.variant() == AbilityVariant.PRIMARY) {
                assertEquals(e.id(), e.family(), e.id() + " is a root and must be its own family");
            } else {
                AirTuning.Entry root = seen.get(e.family());
                assertNotNull(root, e.id() + ": its family must be registered first");
                assertEquals(AbilityVariant.PRIMARY, root.variant());
                assertTrue(e.tier().ordinal() >= root.tier().ordinal(), e.id() + " cannot be below its root's tier");
            }
            assertTrue(slots.computeIfAbsent(e.family(), k -> new HashSet<>()).add(e.variant()),
                    e.family() + " has two " + e.variant() + " variants");
            seen.put(e.id(), e);
        }
    }

    @Test
    void tiersFollowTheSpecTablesAndRulingRBracketTier() {
        for (String f : List.of("air_blast", "air_ball", "air_shield", "air_swipe", "air_pull"))
            assertEquals(MasteryTier.NOVICE, AirTuning.of(AirTuning.NS + f).tier(), f);
        for (String f : List.of("wind_run", "air_bomb", "breath_of_wind", "directed_funnel", "aircupressure"))
            assertEquals(MasteryTier.ADEPT, AirTuning.of(AirTuning.NS + f).tier(), f);
        // R-BRACKET-TIER: the six master-bracket techniques are castable before the anointing.
        for (String f : List.of("air_scooter", "air_spout", "tornado", "air_blades", "concussive_wake", "spiritual_projection"))
            assertEquals(MasteryTier.ADEPT, AirTuning.of(AirTuning.NS + f).tier(), f + " must be ADEPT (R-BRACKET-TIER)");
        assertEquals(MasteryTier.MASTER, AirTuning.of("avatarbending:yangchen_suffocation").tier());
        // The spec's own "(master)" inputs.
        for (String v : List.of("air_shield_cocoon", "wind_run_water", "air_bomb_explosion"))
            assertEquals(MasteryTier.MASTER, AirTuning.of(AirTuning.NS + v).tier(), v);
    }

    @Test
    void everyRowHasCostCooldownAndCanon() {
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            assertTrue(e.chi() > 0f, e.id() + " must cost chi");
            assertTrue(e.cooldown() > 0, e.id() + " must have a cooldown");
            assertTrue(e.drainPerTick() >= 0f, e.id());
            assertFalse(e.name().isBlank(), e.id());
            assertFalse(e.canon().isBlank(), e.id() + " must name its canon technique");
            assertTrue(e.id().startsWith(AirTuning.NS));
        }
    }

    @Test
    void windRunRecastsFastEnoughForTheCannonball() {
        // R4B-CANNONBALL: the cannonball is a recast while running, so the cooldown must be shorter
        // than the shortest run.
        assertTrue(AirTuning.of("avatarbending:wind_run").cooldown() < 60);
    }
}
```

`src/test/java/com/avatarbending/ability/air/AirClipsTest.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.primitive.AnimationClipSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirClipsTest {
    @Test
    void everyTechniqueHasItsOwnClipSet() {
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            AnimationClipSet set = AirClips.of(e.id());
            assertNotNull(set.loop(), e.id() + " can be held, so it needs a loop clip");
        }
        assertEquals(AirTuning.ROSTER.size() + 2, AirClips.all().size(), "43 techniques + glide + flight poses");
    }

    @Test
    void variantsShareTheirFamilysWindupAndLoop() {
        // The client predicts the windup of the EQUIPPED family root (ChargePrediction); a variant
        // is only chosen at release, so its windup/loop must be the root's.
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            if (e.variant() == AbilityVariant.PRIMARY) continue;
            AnimationClipSet root = AirClips.of(e.family());
            assertEquals(root.windup(), AirClips.of(e.id()).windup(), e.id());
            assertEquals(root.loop(), AirClips.of(e.id()).loop(), e.id());
        }
    }

    @Test
    void sixtySixDistinctClipsAndEveryLoopingNameIsUsed() {
        assertEquals(66, AirClips.clipNames().size());
        for (String loop : AirClips.LOOPING) {
            assertTrue(AirClips.clipNames().contains("avatarbending:" + loop), loop + " is not used by any binding");
        }
    }

    @Test
    void breathOfWindWindupIsTheRaisedArmsInhale() {
        // R4B-BREATH-ARMS: the pose reference (AA-7) overrides the spec's "zero arm motion".
        assertEquals("avatarbending:air_breath_windup", AirClips.of("avatarbending:breath_of_wind").windup());
    }
}
```

`src/test/java/com/avatarbending/core/air/bending/AirCastGateTest.java`:

```java
package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirCastGateTest {
    @Test
    void aCalmBenderIsPerfectlyReliable() {
        for (float roll : new float[] {0f, 0.5f, 0.999f}) {
            assertEquals(20, AirCastGate.cooldownTicks(20, 0f, roll));
            assertFalse(AirCastGate.misfires(0f, 1f, roll));
            assertEquals(1.2f, AirCastGate.regenMultiplier(1.2f, 0f, roll, 0f), 1e-6f);
        }
    }

    @Test
    void attachmentStretchesTheCooldownAcrossTheBand() {
        // 4A SpiritualAwareness: worst band 1.2x..2.0x.
        assertEquals(24, AirCastGate.cooldownTicks(20, 100f, 0f));
        assertEquals(40, AirCastGate.cooldownTicks(20, 100f, 1f));
        assertTrue(AirCastGate.cooldownTicks(20, 100f, 0.5f) >= 20);
    }

    @Test
    void onlyChargedCastsMisfire() {
        assertFalse(AirCastGate.misfires(100f, 0f, 0f), "a tap never misfires (spec: charged abilities)");
        assertTrue(AirCastGate.misfires(100f, 1f, 0f), "worst attachment, full charge, low roll misfires");
        assertFalse(AirCastGate.misfires(100f, 1f, 0.99f), "a high roll still lands");
    }

    @Test
    void regenHasTheHighestFloorAndNeverReachesZero() {
        // Air spec 1: "base chi regen is never zero". Worst case: 4A FLOOR 0.5 x worst band 0.3.
        float worst = AirCastGate.regenMultiplier(0.5f, 100f, 0f, 0f);
        assertTrue(worst > 0.1f, "worst air regen must stay well above zero, was " + worst);
        assertEquals(1.15f * AirCastGate.regenMultiplier(1f, 0f, 0f, 0f),
                AirCastGate.regenMultiplier(1f, 0f, 0f, 0.15f), 1e-6f, "monk robes add 15%");
    }

    @Test
    void nonFiniteInputsAreSafe() {
        assertTrue(AirCastGate.regenMultiplier(Float.NaN, Float.NaN, Float.NaN, Float.NaN) > 0f);
        assertEquals(20, AirCastGate.cooldownTicks(20, Float.NaN, Float.NaN));
        assertFalse(AirCastGate.misfires(Float.NaN, Float.NaN, Float.NaN));
    }
}
```

- [ ] **Step 2: Run them - they must fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.ability.air.*" --tests "com.avatarbending.core.air.bending.*" --console=plain`
Expected: FAIL - compilation errors (`AirTuning`, `AirClips`, `AirCastGate` do not exist).

- [ ] **Step 3: Implement `AirTuning`**

`src/main/java/com/avatarbending/ability/air/AirTuning.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.avatarbending.ability.AbilityVariant.MODIFIER;
import static com.avatarbending.ability.AbilityVariant.PRIMARY;
import static com.avatarbending.ability.AbilityVariant.SHIFT;
import static com.avatarbending.core.MasteryTier.ADEPT;
import static com.avatarbending.core.MasteryTier.MASTER;
import static com.avatarbending.core.MasteryTier.NOVICE;

/**
 * The whole air roster as data (Plan 4B, ruling R4B-TUNING). Pure. One row per registered ability
 * id: its family (the root it hangs off, Plan 1D amendment 4), input slot, required tier, chi cost
 * per uncharged cast ({@code CastRules} doubles it at full charge), base cooldown (stretched by
 * spiritual awareness, R-SPIRIT), the per-tick chi drain of a channel (0 for a one-shot), the
 * English name and the Avatar-wiki technique it implements. Spec:
 * docs/superpowers/specs/2026-09-17-air-nomads-design.md section 2.
 *
 * <p>Every number here is CONSTANT: (the air spec gives none). Tiers follow the spec tables, with
 * R-BRACKET-TIER: the six master-bracket techniques are ADEPT so the master seat can teach them before
 * the anointing; the spec's three "(master)" inputs and Yangchen's technique are MASTER.
 */
public final class AirTuning {
    public static final String NS = "avatarbending:";

    public record Entry(String id, String family, AbilityVariant variant, MasteryTier tier,
                        float chi, int cooldown, float drainPerTick, String name, String canon) {
        /** The id without the namespace, e.g. {@code air_blast_kick}. */
        public String path() { return id.substring(NS.length()); }
    }

    public static final List<Entry> ROSTER = List.of(
            // ---- Novice - common scrolls (spec 2, abilities 1-5) ----
            e("air_blast", "air_blast", PRIMARY, NOVICE, 5f, 8, 0f, "Air Blast", "air blast; air punch; thundering gust"),
            e("air_blast_kick", "air_blast", MODIFIER, NOVICE, 6f, 12, 0f, "Air Blast: Air Kick", "air kick"),
            e("air_blast_push", "air_blast", SHIFT, NOVICE, 4f, 40, 0.35f, "Air Blast: Sustained Push", "air blast (sustained push)"),
            e("air_ball", "air_ball", PRIMARY, NOVICE, 7f, 16, 0f, "Air Ball", "air ball"),
            e("air_ball_levitate", "air_ball", MODIFIER, NOVICE, 8f, 30, 0f, "Air Ball: Levitate", "air ball (levitation); fruit pie launch"),
            e("air_shield", "air_shield", PRIMARY, NOVICE, 8f, 40, 0.1f, "Air Shield", "air shield; cushion the forceful fist"),
            e("air_shield_stance", "air_shield", MODIFIER, NOVICE, 6f, 60, 0f, "Air Shield: Stunning Stance", "stunning stance"),
            e("air_shield_cocoon", "air_shield", SHIFT, MASTER, 15f, 200, 0f, "Air Shield: Air Cocoon", "air cocoon"),
            e("air_swipe", "air_swipe", PRIMARY, NOVICE, 6f, 14, 0f, "Air Swipe", "air swipe"),
            e("air_swipe_redirect", "air_swipe", MODIFIER, NOVICE, 7f, 30, 0f, "Air Swipe: Redirect", "air swipe (redirecting a projectile)"),
            e("air_pull", "air_pull", PRIMARY, NOVICE, 5f, 12, 0f, "Air Pull", "air pull / suction"),
            e("air_pull_augment", "air_pull", MODIFIER, NOVICE, 4f, 20, 0f, "Air Pull: Augment", "air manipulation (augmenting thrown objects)"),
            e("air_pull_gather", "air_pull", SHIFT, NOVICE, 6f, 40, 0f, "Air Pull: Gather", "air pull / suction (several objects)"),
            // ---- Adept - rare scrolls (spec 2, abilities 6-10) ----
            e("wind_run", "wind_run", PRIMARY, ADEPT, 8f, 10, 0.15f, "Wind Run", "enhanced speed / wind run; smooth stride; cannonball"),
            e("wind_run_wall", "wind_run", MODIFIER, ADEPT, 8f, 10, 0.2f, "Wind Run: Wall Run", "wind run (vertical surfaces)"),
            e("wind_run_water", "wind_run", SHIFT, MASTER, 12f, 20, 0.3f, "Wind Run: Water Run", "wind run (across water)"),
            e("air_bomb", "air_bomb", PRIMARY, ADEPT, 10f, 60, 0f, "Air Bomb", "air bomb"),
            e("air_bomb_shockwave", "air_bomb", MODIFIER, ADEPT, 14f, 100, 0f, "Air Bomb: Shockwave", "shockwave"),
            e("air_bomb_explosion", "air_bomb", SHIFT, MASTER, 20f, 160, 0f, "Air Bomb: Explosion of Air", "explosion of air"),
            e("breath_of_wind", "breath_of_wind", PRIMARY, ADEPT, 6f, 30, 0.25f, "Breath of Wind", "breath of wind"),
            e("breath_of_wind_amplify", "breath_of_wind", MODIFIER, ADEPT, 4f, 100, 0f, "Breath of Wind: Amplify", "breath of wind (amplifying a whistle or wind chimes)"),
            e("breath_of_wind_twisting", "breath_of_wind", SHIFT, ADEPT, 12f, 120, 0f, "Breath of Wind: Twisting Wind", "twisting wind"),
            e("directed_funnel", "directed_funnel", PRIMARY, ADEPT, 10f, 100, 0f, "Directed Funnel", "directed funnel"),
            e("directed_funnel_aim", "directed_funnel", MODIFIER, ADEPT, 2f, 10, 0f, "Directed Funnel: Aim", "directed funnel (steering the mouth)"),
            e("directed_funnel_returning", "directed_funnel", SHIFT, ADEPT, 14f, 160, 0f, "Directed Funnel: Returning Wind", "returning wind"),
            e("aircupressure", "aircupressure", PRIMARY, ADEPT, 6f, 20, 0f, "Aircupressure", "aircupressure (Tagah)"),
            e("aircupressure_catch", "aircupressure", MODIFIER, ADEPT, 3f, 30, 0f, "Aircupressure: Catch", "aircupressure (catching and redirecting a bullet)"),
            // ---- Master bracket techniques (spec 2, abilities 11-16; ADEPT per R-BRACKET-TIER) ----
            e("air_scooter", "air_scooter", PRIMARY, ADEPT, 10f, 60, 0.2f, "Air Scooter", "air scooter"),
            e("air_scooter_passenger", "air_scooter", MODIFIER, ADEPT, 14f, 100, 0.3f, "Air Scooter: Passenger", "air scooter (carrying a passenger)"),
            e("air_scooter_wheel", "air_scooter", SHIFT, ADEPT, 16f, 120, 0.35f, "Air Scooter: Air Wheel", "air wheel"),
            e("air_spout", "air_spout", PRIMARY, ADEPT, 12f, 100, 0.3f, "Air Spout", "air spout"),
            e("air_spout_levitation", "air_spout", MODIFIER, ADEPT, 12f, 100, 0.3f, "Air Spout: Levitation", "levitation (cloud board)"),
            e("air_spout_cloud", "air_spout", SHIFT, ADEPT, 16f, 300, 0f, "Air Spout: Cloudbending", "cloudbending / cloud manipulation"),
            e("tornado", "tornado", PRIMARY, ADEPT, 18f, 160, 0f, "Tornado", "tornado; air vortex"),
            e("tornado_ride", "tornado", MODIFIER, ADEPT, 16f, 160, 0.4f, "Tornado: Ride", "tornado (riding it)"),
            e("tornado_merge", "tornado", SHIFT, ADEPT, 24f, 240, 0f, "Tornado: Hurricane", "hurricanes (merged tornado)"),
            e("air_blades", "air_blades", PRIMARY, ADEPT, 9f, 24, 0f, "Air Blades", "air blades"),
            e("air_blades_staff", "air_blades", MODIFIER, ADEPT, 10f, 24, 0f, "Air Blades: Staff Crescent", "air blades (staff crescent)"),
            e("concussive_wake", "concussive_wake", PRIMARY, ADEPT, 14f, 80, 0f, "Concussive Wake", "concussive wake"),
            e("concussive_wake_wide", "concussive_wake", MODIFIER, ADEPT, 14f, 80, 0f, "Concussive Wake: Wide Wake", "concussive wake (shorter, wider)"),
            e("spiritual_projection", "spiritual_projection", PRIMARY, ADEPT, 20f, 400, 0.2f, "Spiritual Projection", "spiritual projection"),
            e("spiritual_projection_seek", "spiritual_projection", MODIFIER, ADEPT, 24f, 400, 0.2f, "Spiritual Projection: Seek", "spiritual projection (seeking a bond)"),
            // ---- Spec open item, ruled R-SUFFOCATE: Yangchen's non-lethal version only ----
            e("yangchen_suffocation", "yangchen_suffocation", PRIMARY, MASTER, 25f, 600, 0.4f, "Yangchen's Suffocation", "suffocation (Yangchen's non-lethal use)"));

    private static final Map<String, Entry> BY_ID = new LinkedHashMap<>();
    static {
        for (Entry e : ROSTER) BY_ID.put(e.id(), e);
    }

    private AirTuning() {}

    public static Entry of(String id) {
        Entry e = BY_ID.get(id);
        if (e == null) throw new IllegalArgumentException("not an air technique: " + id);
        return e;
    }

    /** Family roots in roster (= spec) order. */
    public static List<Entry> roots() {
        List<Entry> out = new ArrayList<>();
        for (Entry e : ROSTER) if (e.variant() == PRIMARY) out.add(e);
        return Collections.unmodifiableList(out);
    }

    private static Entry e(String path, String familyPath, AbilityVariant variant, MasteryTier tier,
                           float chi, int cooldown, float drain, String name, String canon) {
        return new Entry(NS + path, NS + familyPath, variant, tier, chi, cooldown, drain, name, canon);
    }
}
```

- [ ] **Step 4: Implement `AirClips`**

`src/main/java/com/avatarbending/ability/air/AirClips.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.primitive.AnimationClipSet;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Which playerAnimator clips each air technique plays (Plan 1C binding, ruling R4B-ANIM). Pure.
 * Every one of the 43 ids has its own set because the release clip is looked up under the id the
 * cast VfxSpec carries - the VARIANT's (client.anim.CastAnimations.onCast). Variants share their
 * root's windup and loop (the client predicts the equipped root's windup before the variant is
 * known). The JSON files are generated by build_scripts/air/gen_air_clips.py from the 2026-10-02
 * pose reference; the clip names here and the generator's names must match (AirClipJsonTest).
 */
public final class AirClips {
    public static final String GLIDE_POSE = "avatarbending:air_glide";
    public static final String FLIGHT_POSE = "avatarbending:air_flight";

    /** Clip names (no namespace) authored with "loop": true - charge loops and channel releases. */
    public static final Set<String> LOOPING = Set.of(
            "air_bagua_loop", "air_blast_loop", "air_blast_push_release", "air_ball_loop",
            "air_shield_release", "air_swipe_loop", "air_wind_run_loop", "air_wind_run_wall_release",
            "air_bomb_loop", "air_breath_loop", "air_funnel_loop", "air_acu_loop", "air_scooter_loop",
            "air_scooter_wheel_release", "air_spout_loop", "air_spout_board_release", "air_tornado_loop",
            "air_tornado_ride_release", "air_blades_loop", "air_wake_circle_loop", "air_projection_loop",
            "air_suffocation_release", "air_glide_hang", "air_flight_hover");

    private static final String NS = "avatarbending:";
    private static final Map<String, AnimationClipSet> BY_ID = new LinkedHashMap<>();

    static {
        put("air_blast", "air_blast_windup", "air_blast_loop", "air_blast_release");
        put("air_blast_kick", "air_blast_windup", "air_blast_loop", "air_blast_kick_release");
        put("air_blast_push", "air_blast_windup", "air_blast_loop", "air_blast_push_release");
        put("air_ball", "air_ball_windup", "air_ball_loop", "air_ball_release");
        put("air_ball_levitate", "air_ball_windup", "air_ball_loop", "air_ball_levitate_release");
        put("air_shield", "air_bagua_windup", "air_bagua_loop", "air_shield_release");
        put("air_shield_stance", "air_bagua_windup", "air_bagua_loop", "air_shield_stance_release");
        put("air_shield_cocoon", "air_bagua_windup", "air_bagua_loop", "air_shield_cocoon_release");
        put("air_swipe", "air_swipe_windup", "air_swipe_loop", "air_swipe_release");
        put("air_swipe_redirect", "air_swipe_windup", "air_swipe_loop", "air_swipe_redirect_release");
        put("air_pull", "air_bagua_windup", "air_bagua_loop", "air_pull_release");
        put("air_pull_augment", "air_bagua_windup", "air_bagua_loop", "air_pull_augment_release");
        put("air_pull_gather", "air_bagua_windup", "air_bagua_loop", "air_pull_gather_release");
        put("wind_run", "air_wind_run_windup", "air_wind_run_loop", "air_wind_run_loop");
        put("wind_run_wall", "air_wind_run_windup", "air_wind_run_loop", "air_wind_run_wall_release");
        put("wind_run_water", "air_wind_run_windup", "air_wind_run_loop", "air_wind_run_loop");
        put("air_bomb", "air_bomb_windup", "air_bomb_loop", "air_bomb_release");
        put("air_bomb_shockwave", "air_bomb_windup", "air_bomb_loop", "air_bomb_shockwave_release");
        put("air_bomb_explosion", "air_bomb_windup", "air_bomb_loop", "air_bomb_explosion_release");
        put("breath_of_wind", "air_breath_windup", "air_breath_loop", "air_breath_release");
        put("breath_of_wind_amplify", "air_breath_windup", "air_breath_loop", "air_breath_amplify_release");
        put("breath_of_wind_twisting", "air_breath_windup", "air_breath_loop", "air_breath_twisting_release");
        put("directed_funnel", "air_funnel_windup", "air_funnel_loop", "air_funnel_release");
        put("directed_funnel_aim", "air_funnel_windup", "air_funnel_loop", "air_funnel_aim_release");
        put("directed_funnel_returning", "air_funnel_windup", "air_funnel_loop", "air_funnel_returning_release");
        put("aircupressure", "air_acu_windup", "air_acu_loop", "air_acu_release");
        put("aircupressure_catch", "air_acu_windup", "air_acu_loop", "air_acu_catch_release");
        put("air_scooter", "air_scooter_windup", "air_scooter_loop", "air_scooter_loop");
        put("air_scooter_passenger", "air_scooter_windup", "air_scooter_loop", "air_scooter_loop");
        put("air_scooter_wheel", "air_scooter_windup", "air_scooter_loop", "air_scooter_wheel_release");
        put("air_spout", "air_spout_windup", "air_spout_loop", "air_spout_loop");
        put("air_spout_levitation", "air_spout_windup", "air_spout_loop", "air_spout_board_release");
        put("air_spout_cloud", "air_spout_windup", "air_spout_loop", "air_spout_cloud_release");
        put("tornado", "air_tornado_windup", "air_tornado_loop", "air_tornado_release");
        put("tornado_ride", "air_tornado_windup", "air_tornado_loop", "air_tornado_ride_release");
        put("tornado_merge", "air_tornado_windup", "air_tornado_loop", "air_tornado_release");
        put("air_blades", "air_blades_windup", "air_blades_loop", "air_blades_release");
        put("air_blades_staff", "air_blades_windup", "air_blades_loop", "air_blades_staff_release");
        put("concussive_wake", "air_bagua_windup", "air_wake_circle_loop", "air_wake_release");
        put("concussive_wake_wide", "air_bagua_windup", "air_wake_circle_loop", "air_wake_wide_release");
        put("spiritual_projection", "air_projection_windup", "air_projection_loop", "air_projection_loop");
        put("spiritual_projection_seek", "air_projection_windup", "air_projection_loop", "air_projection_loop");
        put("yangchen_suffocation", "air_bagua_windup", "air_bagua_loop", "air_suffocation_release");
        // Pose hooks (ruling R4B-POSES): bound for ANIMATIONS only, never in the ability registry.
        put("air_glide", "air_glide_hang", "air_glide_hang", "air_glide_hang");
        put("air_flight", "air_flight_hover", "air_flight_hover", "air_flight_hover");
    }

    private AirClips() {}

    private static void put(String idPath, String windup, String loop, String release) {
        BY_ID.put(NS + idPath, new AnimationClipSet(NS + windup, NS + loop, NS + release, null));
    }

    public static AnimationClipSet of(String id) {
        AnimationClipSet set = BY_ID.get(id);
        if (set == null) throw new IllegalArgumentException("no air clips for " + id);
        return set;
    }

    public static Map<String, AnimationClipSet> all() { return Collections.unmodifiableMap(BY_ID); }

    /** Every distinct namespaced clip name any binding uses. */
    public static Set<String> clipNames() {
        Set<String> out = new LinkedHashSet<>();
        for (AnimationClipSet s : BY_ID.values()) {
            out.add(s.windup());
            if (s.loop() != null) out.add(s.loop());
            out.add(s.release());
        }
        return out;
    }
}
```

- [ ] **Step 5: Implement `AirCastGate`**

`src/main/java/com/avatarbending/core/air/bending/AirCastGate.java`:

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.core.air.SpiritualAwareness;

/**
 * Spiritual awareness applied to one cast and one regen sample (R-SPIRIT, ruling
 * R4B-SPIRIT-WIRING). Pure. "Weakened and unreliable" (air spec, passives table) is 4A's band;
 * this class only decides how a cast and a regen sample use it.
 */
public final class AirCastGate {
    private AirCastGate() {}

    /** The cooldown actually applied: the base stretched by the band, never shorter than the base. */
    public static int cooldownTicks(int base, float attachment, float roll) {
        if (base <= 0) return base;
        float m = SpiritualAwareness.cooldownMultiplier(finite(attachment), finite(roll));
        return Math.max(base, Math.round(base * m));
    }

    /** Only charged casts misfire (spec: "makes charged abilities misfire"). */
    public static boolean misfires(float attachment, float charge, float roll) {
        return SpiritualAwareness.misfires(finite(attachment), finite(charge), finite(roll));
    }

    /**
     * One regen sample's multiplier: element conditions (4A AirChiConditions, already floored and
     * capped) x the unreliability band x (1 + clothing chi bonus). Never zero for a finite
     * conditions value - air has no negation row (spec 1).
     */
    public static float regenMultiplier(float conditions, float attachment, float roll, float clothingChiRegen) {
        float c = Float.isFinite(conditions) && conditions > 0f ? conditions : 1f;
        float bonus = Float.isFinite(clothingChiRegen) ? Math.max(0f, clothingChiRegen) : 0f;
        return c * SpiritualAwareness.regenMultiplier(finite(attachment), finite(roll)) * (1f + bonus);
    }

    private static float finite(float v) { return Float.isFinite(v) ? v : 0f; }
}
```

- [ ] **Step 6: Run the tests - they must pass**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.ability.air.*" --tests "com.avatarbending.core.air.bending.*" --console=plain`
Expected: PASS (5 + 4 + 5 tests).

- [ ] **Step 7: Prove they can fail** (one at a time; red, restore, green; record in the report)
(a) In `AirTuning`, change `air_scooter`'s tier to `MASTER` -> `tiersFollowTheSpecTablesAndRulingRBracketTier` FAILS.
(b) In `AirClips`, change `air_shield_stance`'s windup to `"air_shield_release"` -> `variantsShareTheirFamilysWindupAndLoop` FAILS.
(c) In `AirCastGate.cooldownTicks`, replace the `SpiritualAwareness.cooldownMultiplier(...)` call with `1f` -> `attachmentStretchesTheCooldownAcrossTheBand` FAILS.
(d) In `AirCastGate.regenMultiplier`, drop `* (1f + bonus)` -> `regenHasTheHighestFloorAndNeverReachesZero` FAILS.
(e) In `AirClips`, change `breath_of_wind`'s windup to `"air_bagua_windup"` -> `breathOfWindWindupIsTheRaisedArmsInhale` FAILS.

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/avatarbending/ability/air/AirTuning.java src/main/java/com/avatarbending/ability/air/AirClips.java src/main/java/com/avatarbending/core/air/bending/AirCastGate.java src/test/java/com/avatarbending/ability/air/AirTuningTest.java src/test/java/com/avatarbending/ability/air/AirClipsTest.java src/test/java/com/avatarbending/core/air/bending/AirCastGateTest.java
git commit -m "feat(air): the 43-technique roster, clip table and spiritual-awareness cast gate (pure)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Task 2: `AirLinks`, `AirDamage`, `AirTechnique`, `AirCast`, `AirAbilities` and the one registry hook

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/bending/AirLinks.java`
- Create: `src/main/java/com/avatarbending/core/air/bending/AirDamage.java`
- Create: `src/main/resources/data/avatarbending/damage_type/air_bending.json`
- Create: `src/main/java/com/avatarbending/ability/air/AirTechnique.java`
- Create: `src/main/java/com/avatarbending/ability/air/AirCast.java`
- Create: `src/main/java/com/avatarbending/ability/air/AirAbilities.java`
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java` (one line - ledger it)
- Modify: `src/main/resources/assets/avatarbending/lang/en_us.json` (start the 4B block)
- Test: `src/test/java/com/avatarbending/ability/air/AirTechniqueTest.java`

**Interfaces:**
- Consumes: D2-D13 (through `AirLinks` only), `ServerAbility`, `AbilityContext`, `AbilityRegistry`,
  `AnimationBinding`, `AirTuning`, `AirClips`, `AirCastGate`.
- Produces: `AirLinks.Hit {GUST, SUSTAINED, SPIRAL}`, `FocusStat`, `Phase {WINDUP, RELEASE, IMPACT, LOOP, PULSE}`
  and the adapter methods below; `AirDamage.AIR_BENDING`, `source(level, direct, causing)`;
  `AirTechnique(entry, body)`, `AirTechnique.Body`, `AirTechnique.withFixedRoll(float, BooleanSupplier)`;
  `AirCast` helpers; `AirAbilities.bootstrap(registry, animations)`, `AirAbilities.add(...)`.

- [ ] **Step 1: Write the failing test**

`src/test/java/com/avatarbending/ability/air/AirTechniqueTest.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationPhase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirTechniqueTest {
    @Test
    void aTechniqueIsExactlyItsRosterRow() {
        AirTuning.Entry kick = AirTuning.of("avatarbending:air_blast_kick");
        AirTechnique t = new AirTechnique(kick, c -> {});
        assertEquals(kick.id(), t.id());
        assertEquals(Element.AIR, t.element());
        assertEquals(kick.tier(), t.requiredTier());
        assertEquals(kick.chi(), t.chiCost());
        assertEquals(kick.cooldown(), t.cooldownTicks());
        assertEquals("avatarbending:air_blast", t.family());
        assertEquals(AbilityVariant.MODIFIER, t.variant());
        assertEquals("air_blast_kick", t.translationKey());
    }

    @Test
    void addRegistersTheTechniqueAndItsOwnReleaseClip() {
        AbilityRegistry registry = new AbilityRegistry();
        AnimationBinding animations = new AnimationBinding();
        AirAbilities.add(registry, animations, "avatarbending:air_blast", c -> {});
        AirAbilities.add(registry, animations, "avatarbending:air_blast_kick", c -> {});
        assertEquals("avatarbending:air_blast_kick",
                registry.resolve("avatarbending:air_blast", AbilityVariant.MODIFIER));
        assertEquals("avatarbending:air_blast_kick_release",
                animations.clipFor("avatarbending:air_blast_kick", AnimationPhase.RELEASE).orElseThrow(),
                "the variant's release clip is keyed by the variant's id (R4B-ANIM)");
        assertEquals(0, animations.strikeTicks("avatarbending:air_blast_kick"), "R4B-STRIKE0");
    }
}
```

- [ ] **Step 2: Run it - it must fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.ability.air.AirTechniqueTest" --console=plain`
Expected: FAIL - `AirTechnique` / `AirAbilities` do not exist.

- [ ] **Step 3: `AirLinks` - the only 4A/4C adapter**

`src/main/java/com/avatarbending/core/air/bending/AirLinks.java`:

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.block.air.WindChimesBlock;
import com.avatarbending.core.air.AirCapability;
import com.avatarbending.core.air.AirChiSampler;
import com.avatarbending.core.air.AirClothingHandler;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirEncounters;
import com.avatarbending.core.air.SpiritualAwareness;
import com.avatarbending.core.air.SpiritualAwarenessHandler;
import com.avatarbending.core.air.StaffFocus;
import com.avatarbending.core.air.sound.AirCueTable;
import com.avatarbending.item.air.AirFocus;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.item.air.FruitPieItem;
import com.avatarbending.registry.AirSounds;
import com.avatarbending.world.air.AirTempleHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * The ONE place Plan 4B names Plan 4A and Plan 4C types (ruling R4B-PREREQ). Both plans were
 * unexecuted when 4B was written; if their executed names drift, only this file changes.
 * MC-aware adapter (like core/fire/FireDamage). Every hook here is server-side.
 */
public final class AirLinks {
    /** 4C's straw/door classification (ruling R4B-SPIRAL); mapped onto AirTempleHooks.AirHit. */
    public enum Hit { GUST, SUSTAINED, SPIRAL }
    public enum FocusStat { RANGE, RADIUS, DAMAGE }
    /** A cue phase; the cue itself is 4C's AirCueTable entry "<FAMILY>_<PHASE>". */
    public enum Phase { WINDUP, RELEASE, IMPACT, LOOP, PULSE }

    private AirLinks() {}

    // ---- Plan 4A Tasks 1-3: attachment (R-SPIRIT) ----

    public static float attachment(Player player) {
        return AirData.of(player).resolve().map(d -> d.state().getAttachment()).orElse(0f);
    }

    /** Raises attachment (Yangchen's cost). Clamped by AirState; synced to the owner. */
    public static void addAttachment(ServerPlayer player, float amount) {
        AirData.of(player).ifPresent(d -> d.state().setAttachment(d.state().getAttachment() + amount));
        if (player.connection != null) AirCapability.sync(player);
    }

    /** R-FLIGHT via 4A Tasks 3 and 7: zero attachment in every canon sense. */
    public static boolean canFlyUnassisted(Player player) {
        return AirData.of(player).resolve().map(d -> SpiritualAwareness.canFlyUnassisted(d.state(),
                SpiritualAwarenessHandler.carriedUnits(player),
                SpiritualAwarenessHandler.storedUnits(player))).orElse(false);
    }

    /** 4A Task 11's glider flag. */
    public static boolean isGliding(Player player) {
        return AirData.of(player).resolve().map(d -> d.state().isGliding()).orElse(false);
    }

    // ---- Plan 4A Tasks 4 and 6: chi (R-CHIWIRE) ----

    public static float chiConditions(Player player) { return AirChiSampler.multiplier(player); }

    public static float clothingChiRegen(Player player) { return AirClothingHandler.bonusFor(player).chiRegen(); }

    // ---- Plan 4A Tasks 5, 9, 10: focus, encounters, items ----

    public static float focus(LivingEntity entity, FocusStat stat) {
        return AirFocus.multiplier(entity, StaffFocus.Stat.valueOf(stat.name()));
    }

    /** An airbender staff or mechanist's glider in either hand (spec 3: the narrow profile). */
    public static boolean holdsStaff(LivingEntity entity) { return StaffFocus.isStaff(AirFocus.kindFor(entity)); }

    /** "People unused to fighting air" - call on every air hit on a living target. */
    public static void onHitLiving(ServerPlayer bender, LivingEntity target) { AirEncounters.onAirAbilityHit(bender, target); }

    public static boolean holdsWhistle(Player p) {
        return p.getMainHandItem().getItem() instanceof BisonWhistleItem
                || p.getOffhandItem().getItem() instanceof BisonWhistleItem;
    }

    public static int blowWhistle(ServerPlayer p, double range) { return BisonWhistleItem.blow(p, range); }

    public static boolean isFruitPie(ItemStack stack) { return stack.getItem() instanceof FruitPieItem; }

    // ---- Plan 4C Task 9: temple hooks (called after 4B's own validation) ----

    public static boolean templeBlock(ServerLevel level, BlockPos pos, ServerPlayer bender, float power, Hit kind, Vec3 dir) {
        return AirTempleHooks.onAirHitsBlock(level, pos, bender, power, AirTempleHooks.AirHit.valueOf(kind.name()), dir);
    }

    public static boolean templeEntity(Entity target, Vec3 impulse, ServerPlayer bender) {
        return AirTempleHooks.onAirHitsEntity(target, impulse, bender);
    }

    /** The invention path (spec 4 stage 2): call every 10 ticks while the scooter is ridden. */
    public static boolean scooterActive(ServerPlayer rider) { return AirTempleHooks.onAirScooterActive(rider); }

    /** Rings every wind chime within {@code r} horizontally / 4 vertically; returns how many rang. */
    public static int ringChimesNear(ServerLevel level, BlockPos centre, int r, ServerPlayer bender) {
        int rung = 0;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-r, -4, -r), centre.offset(r, 4, r))) {
            if (level.getBlockState(p).getBlock() instanceof WindChimesBlock
                    && WindChimesBlock.ringByAir(level, p.immutable(), bender)) rung++;
        }
        return rung;
    }

    // ---- Plan 4C Task 13: sound (the code-side layering helper, R-LAYERING) ----

    /**
     * Plays {@code familyId}'s cue for {@code phase} (4C AirCueTable naming "<FAMILY>_<PHASE>"); a
     * family without that phase plays nothing. Server side: everyone nearby hears every layer.
     */
    public static void cueFor(Level level, Vec3 at, String familyId, Phase phase) {
        if (level.isClientSide()) return;
        String path = familyId.contains(":") ? familyId.substring(familyId.indexOf(':') + 1) : familyId;
        String suffix = "_" + phase.name();
        for (AirCueTable.AirCue cue : AirCueTable.forAbility(path)) {
            if (cue.name().endsWith(suffix)) {
                AirSounds.play(level, at.x, at.y, at.z, cue, SoundSource.PLAYERS);
                return;
            }
        }
    }

    /** The family root of a registered id (itself for a root or an unknown id). */
    public static String familyOf(String abilityId) {
        return Abilities.REGISTRY.familyRoot(abilityId).map(Ability::id).orElse(abilityId);
    }

    /** Lower-case path of an id, for logs. */
    public static String path(String id) { return id.substring(id.indexOf(':') + 1).toLowerCase(Locale.ROOT); }
}
```

- [ ] **Step 4: `AirDamage` and its data**

`src/main/resources/data/avatarbending/damage_type/air_bending.json`:

```json
{
  "effects": "hurt",
  "exhaustion": 0.1,
  "message_id": "avatarbending.air_bending",
  "scaling": "when_caused_by_living_non_player"
}
```

`src/main/java/com/avatarbending/core/air/bending/AirDamage.java`:

```java
package com.avatarbending.core.air.bending;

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
 * Air bending damage (ruling R4B-AIRDAMAGE; mirrors core/fire/FireDamage, Plan 1D Amendment 1).
 * Type {@code avatarbending:air_bending}: not fire, not a projectile tag. Always pass the bender as
 * the causing entity: kill credit, aggro, the death message and Plan 4A's kill attachment all read it.
 */
public final class AirDamage {
    public static final ResourceKey<DamageType> AIR_BENDING = ResourceKey.create(
            Registries.DAMAGE_TYPE, new ResourceLocation(AvatarBending.MODID, "air_bending"));

    private AirDamage() {}

    public static DamageSource source(ServerLevel level, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(AIR_BENDING), direct, causing);
    }

    public static DamageSource source(ServerPlayer caster) { return source(caster.serverLevel(), caster, caster); }
}
```

- [ ] **Step 5: `AirTechnique`**

`src/main/java/com/avatarbending/ability/air/AirTechnique.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirCastGate;
import com.avatarbending.core.air.bending.AirLinks;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Every air ability id is one of these (ruling R4B-TECHNIQUE): its definition is its
 * {@link AirTuning} row, its behaviour a {@link Body} in the family class. Runs only on the server,
 * from {@code AbilityCaster.tryCast}, which has already validated the cast, spent chi and set the
 * base cooldown.
 *
 * <p>Spiritual awareness (R-SPIRIT, ruling R4B-SPIRIT-WIRING): the cooldown is re-set to the base
 * stretched by the attachment band, and a charged cast may misfire - chi and cooldown stay spent,
 * because "weakened and unreliable" is the canon target, not a refund.
 */
public final class AirTechnique implements ServerAbility {
    @FunctionalInterface
    public interface Body { void run(AirCast cast); }

    /** GameTest seam: every roll during {@link #withFixedRoll} returns this. Server thread only. */
    private static Float fixedRoll;

    private final AirTuning.Entry entry;
    private final Body body;

    public AirTechnique(AirTuning.Entry entry, Body body) {
        this.entry = Objects.requireNonNull(entry, "entry");
        this.body = Objects.requireNonNull(body, "body");
    }

    public AirTuning.Entry entry() { return entry; }

    @Override public String id() { return entry.id(); }
    @Override public Element element() { return Element.AIR; }
    @Override public MasteryTier requiredTier() { return entry.tier(); }
    @Override public float chiCost() { return entry.chi(); }
    @Override public int cooldownTicks() { return entry.cooldown(); }
    @Override public String family() { return entry.family(); }
    @Override public AbilityVariant variant() { return entry.variant(); }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        float attachment = AirLinks.attachment(player);
        ctx.state().cooldowns().set(id(), AirCastGate.cooldownTicks(cooldownTicks(), attachment, roll(player)));
        AirCast cast = new AirCast(ctx, entry);
        if (AirCastGate.misfires(attachment, ctx.charge(), roll(player))) {
            cast.misfire();
            return;
        }
        body.run(cast);
    }

    private static float roll(ServerPlayer player) {
        Float fixed = fixedRoll;
        return fixed != null ? fixed : player.getRandom().nextFloat();
    }

    /** Runs {@code action} with every spiritual-awareness roll fixed (GameTests); restored in finally. */
    public static boolean withFixedRoll(float roll, BooleanSupplier action) {
        Float previous = fixedRoll;
        fixedRoll = roll;
        try {
            return action.getAsBoolean();
        } finally {
            fixedRoll = previous;
        }
    }
}
```

- [ ] **Step 6: `AirCast`**

`src/main/java/com/avatarbending/ability/air/AirCast.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.bending.AirLinks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Everything a technique body needs about its cast. Server side only. */
public final class AirCast {
    private final AbilityContext ctx;
    private final AirTuning.Entry entry;

    AirCast(AbilityContext ctx, AirTuning.Entry entry) {
        this.ctx = ctx;
        this.entry = entry;
    }

    public AbilityContext ctx() { return ctx; }
    public AirTuning.Entry entry() { return entry; }
    public ServerPlayer player() { return ctx.player(); }
    public ServerLevel level() { return ctx.player().serverLevel(); }
    public BenderState state() { return ctx.state(); }
    public float charge() { return ctx.charge(); }
    public String id() { return entry.id(); }
    public String family() { return entry.family(); }
    public ResourceLocation abilityId() { return ctx.abilityId(); }

    public Vec3 eye() { return player().getEyePosition(); }
    public Vec3 look() { return player().getLookAngle(); }

    /** The look direction flattened; the body yaw when looking straight up or down. */
    public Vec3 horizontalLook() {
        Vec3 l = look();
        Vec3 h = new Vec3(l.x, 0, l.z);
        return h.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0f, player().getYRot()) : h.normalize();
    }

    /** The striking hand: half a block ahead of the eye, a little below it. */
    public Vec3 hand() { return eye().add(look().scale(0.5)).add(0, -0.35, 0); }

    /** The kicking foot: half a block ahead at knee height. */
    public Vec3 foot() { return player().position().add(horizontalLook().scale(0.6)).add(0, 0.5, 0); }

    /** The mouth (Breath of Wind). */
    public Vec3 mouth() { return eye().add(look().scale(0.3)).add(0, -0.1, 0); }

    // Staff / fan focus (spec 3: "every ability's radius, range or damage gets a staff multiplier").
    public float range(float base) { return base * AirLinks.focus(player(), AirLinks.FocusStat.RANGE); }
    public float radius(float base) { return base * AirLinks.focus(player(), AirLinks.FocusStat.RADIUS); }
    public float damage(float base) { return base * AirLinks.focus(player(), AirLinks.FocusStat.DAMAGE); }

    /** This family's cue for {@code phase}, at the caster. */
    public void cue(AirLinks.Phase phase) { AirLinks.cueFor(level(), player().position(), family(), phase); }

    /**
     * The cast-moment effect (ruling R4B-ANIM). At least one per cast, LAST in the body (after any
     * channel start, whose replaced predecessor broadcasts RECOVER first): played while the cast
     * window is open, its packet carries THIS id, which is what makes the client play this id's
     * release clip. Further cast-moment specs are de-duplicated by 1C's ReleaseDedupe.
     */
    public void castPuff(Vec3 at, Vec3 dir) { ctx.vfx().play(AirVfx.puff(at, dir, charge())); }

    /** Starts this family's channel with this row's drain (ruling R4B-CHANNEL). */
    public void startChannel(AirChannel channel, int maxTicks) {
        AirChannels.start(player(), state(), family(), channel, maxTicks, entry.drainPerTick());
    }

    /** A misfire (R-SPIRIT): a dying puff, the breath cue, a short action-bar line. */
    void misfire() {
        ctx.vfx().play(AirVfx.fizzle(hand()));
        cue(AirLinks.Phase.WINDUP);
        if (player().connection != null) {
            player().displayClientMessage(Component.translatable("message.avatarbending.air.misfire"), true);
        }
    }
}
```

`AirVfx`, `AirChannel` and `AirChannels` are created in Tasks 4 and 6. **This task therefore cannot
compile on its own**: create the three as minimal compiling skeletons now and let Tasks 4/6
replace them wholesale:

```java
// src/main/java/com/avatarbending/ability/air/AirVfx.java (skeleton; Task 4 replaces the file)
package com.avatarbending.ability.air;
import com.avatarbending.ability.VfxSpec;
import net.minecraft.world.phys.Vec3;
public final class AirVfx {
    private AirVfx() {}
    public static VfxSpec puff(Vec3 at, Vec3 dir, float power) { return VfxSpec.builder().build(); }
    public static VfxSpec fizzle(Vec3 at) { return VfxSpec.builder().build(); }
}
```

```java
// src/main/java/com/avatarbending/ability/air/AirChannel.java (skeleton; Task 6 replaces the file)
package com.avatarbending.ability.air;
public interface AirChannel {}
```

```java
// src/main/java/com/avatarbending/ability/air/AirChannels.java (skeleton; Task 6 replaces the file)
package com.avatarbending.ability.air;
import com.avatarbending.core.BenderState;
import net.minecraft.server.level.ServerPlayer;
public final class AirChannels {
    private AirChannels() {}
    public static void start(ServerPlayer p, BenderState s, String family, AirChannel c, int max, float drain) {
        throw new UnsupportedOperationException("AirChannels arrives in Plan 4B Task 6");
    }
}
```

(An empty `VfxSpec` is valid: `VfxSpec` only caps sizes. Nothing calls `startChannel` before Task 6.)

- [ ] **Step 7: `AirAbilities` and the registry hook**

`src/main/java/com/avatarbending/ability/air/AirAbilities.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.primitive.AnimationBinding;

/**
 * Element-specific registration hook for Air (merge-safety ruling R-MS, as 1D's FireAbilities):
 * the shared Abilities.bootstrap calls this ONE method; each 4B family task appends ONE line.
 * Registration order is the radial wheel's order (spec table order).
 */
public final class AirAbilities {
    private AirAbilities() {}

    public static void bootstrap(AbilityRegistry registry, AnimationBinding animations) {
        // One line per family, appended by Plan 4B Tasks 9-25, then AirFlight (Task 26).
    }

    /** Registers one technique (root before its variants) and its own clip set, strike 0 (R4B-STRIKE0). */
    static AirTechnique add(AbilityRegistry registry, AnimationBinding animations, String id, AirTechnique.Body body) {
        AirTechnique technique = new AirTechnique(AirTuning.of(id), body);
        registry.register(technique);
        animations.register(id, AirClips.of(id), 0f);
        return technique;
    }
}
```

In `src/main/java/com/avatarbending/ability/Abilities.java`, inside `bootstrap()`, insert exactly one
line immediately before `bootstrapped = true;` (after the `FireAbilities.bootstrap(...)` line if
1D's milestone has brought it in):

```java
        com.avatarbending.ability.air.AirAbilities.bootstrap(REGISTRY, ANIMATIONS); // Plan 4B (R-MS)
```

Ledger: `4B shared-file touch: Abilities.bootstrap +1 line`.

- [ ] **Step 8: Lang - start the contiguous 4B block**

In `src/main/resources/assets/avatarbending/lang/en_us.json`, after the current last entry (add the
comma to it), append - and keep every later 4B key directly after the last 4B key:

```json
  "death.attack.avatarbending.air_bending": "%1$s was struck down by %2$s's airbending",
  "death.attack.avatarbending.air_bending.player": "%1$s was struck down by airbending while fighting %2$s",
  "death.attack.avatarbending.air_bending.item": "%1$s was struck down by %2$s's airbending using %3$s",
  "message.avatarbending.air.misfire": "Your airbending falters"
```

- [ ] **Step 9: Run the test and the build**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL; `AirTechniqueTest` 2/2 PASS; `ClientBoundaryTest` PASS. (That the
shared `Abilities.bootstrap` really reaches the hook is proved by Task 9's
`AirBlastDefinitionTest`, the first family registered through it.)

- [ ] **Step 10: Prove the test can fail.** In `AirAbilities.add`, register the clips under
`technique.family()` instead of `id` -> `addRegistersTheTechniqueAndItsOwnReleaseClip` FAILS
(duplicate binding / wrong clip). Restore.

- [ ] **Step 11: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/bending/AirLinks.java src/main/java/com/avatarbending/core/air/bending/AirDamage.java src/main/resources/data/avatarbending/damage_type/air_bending.json src/main/java/com/avatarbending/ability/air/AirTechnique.java src/main/java/com/avatarbending/ability/air/AirCast.java src/main/java/com/avatarbending/ability/air/AirAbilities.java src/main/java/com/avatarbending/ability/air/AirVfx.java src/main/java/com/avatarbending/ability/air/AirChannel.java src/main/java/com/avatarbending/ability/air/AirChannels.java src/main/java/com/avatarbending/ability/Abilities.java src/main/resources/assets/avatarbending/lang/en_us.json src/test/java/com/avatarbending/ability/air/AirTechniqueTest.java
git commit -m "feat(air): AirTechnique with spiritual-awareness gate, AirLinks adapter, air damage, registry hook

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Task 3: `AirWorldEdit` - extinguish, scatter snow, shear, cut, cool lava

Master spec 5.4 "Air: pushes entities, items and projectiles; extinguishes fires and blows out
candles; scatters snow layers; gale slice shears leaves, grass and flowers" + R-WORLD's
`air_cuttable` whitelist + R4B-MAGMA. Every edit reuses `FireWorldEdit`'s routine.

**Files:**
- Modify: `src/main/java/com/avatarbending/primitive/FireWorldEdit.java` (two modifiers; ledger)
- Create: `src/main/java/com/avatarbending/primitive/AirWorldEdit.java`
- Create: `src/main/resources/data/avatarbending/tags/blocks/air_cuttable.json`
- Create: `src/main/java/com/avatarbending/gametest/air/AirWorldEditGameTests.java`

**Interfaces:**
- Consumes: `FireWorldEdit.place(ServerLevel, ServerPlayer, BlockPos, Direction, BlockState, BlockEditBudget)`
  and `FireWorldEdit.breakBlock(ServerLevel, ServerPlayer, BlockPos, BlockState, BlockEditBudget)`
  (made package-private here), `BlockEditBudget`.
- Produces: `AirWorldEdit.AIR_CUTTABLE`; `extinguish`, `scatterSnow`, `shear`, `cut`, `coolLava` -
  all `(ServerLevel, ServerPlayer actor, BlockPos, Direction face, BlockEditBudget) -> boolean`.

- [ ] **Step 1: Make the two routines package-private**

In `FireWorldEdit.java` change exactly these two declarations (line 217 and line 267):

```java
    private static boolean place(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
```
to
```java
    static boolean place(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
```
and
```java
    private static boolean breakBlock(ServerLevel level, ServerPlayer actor, BlockPos pos,
```
to
```java
    static boolean breakBlock(ServerLevel level, ServerPlayer actor, BlockPos pos,
```

Add one sentence to the class javadoc's "Place routine" paragraph: `Package-private so
AirWorldEdit (Plan 4B) reuses this exact routine.` Ledger: `4B shared-file touch: FireWorldEdit
place/breakBlock private -> package-private (R4B-WORLDEDIT-ACCESS)`.

- [ ] **Step 2: Write the failing GameTests**

`src/main/java/com/avatarbending/gametest/air/AirWorldEditGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.BlockEditBudget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.newDetachedServerPlayer;

/** Plan 4B Task 3: air's world edits through FireWorldEdit's vetoable routine (master spec 5.4, R-WORLD). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirWorldEditGameTests {
    private AirWorldEditGameTests() {}

    private static boolean noItemsNear(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(h.absolutePos(BlockPos.ZERO)).inflate(16)).isEmpty();
    }

    @GameTest(template = "empty")
    public static void airPutsOutFireCandlesAndCampfires(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.FIRE);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        BlockEditBudget budget = new BlockEditBudget(8);
        boolean fire = AirWorldEdit.extinguish(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.UP, budget);
        boolean candle = AirWorldEdit.extinguish(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, budget);
        boolean camp = AirWorldEdit.extinguish(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.UP, budget);
        helper.assertTrue(fire && candle && camp, "all three must be put out");
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).isAir(), "the fire must be gone");
        helper.assertFalse(helper.getBlockState(new BlockPos(4, 1, 2)).getValue(BlockStateProperties.LIT), "candle blown out");
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 2)).is(Blocks.CAMPFIRE), "the campfire stays a campfire");
        helper.assertFalse(helper.getBlockState(new BlockPos(6, 1, 2)).getValue(BlockStateProperties.LIT), "campfire dowsed");
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(6, 1, 2))) != null,
                "a LIT-only change keeps the campfire's block entity (R-CAMPFIRE)");
        helper.assertTrue(noItemsNear(helper), "nothing drops");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airScattersSnowLayersOneAtATimeButNotSnowBlocks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 3));
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.SNOW_BLOCK);
        BlockEditBudget budget = new BlockEditBudget(8);
        AirWorldEdit.scatterSnow(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.UP, budget);
        AirWorldEdit.scatterSnow(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, budget);
        boolean block = AirWorldEdit.scatterSnow(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.UP, budget);
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).getValue(SnowLayerBlock.LAYERS) == 2, "3 layers become 2");
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 2)).isAir(), "the last layer blows away");
        helper.assertFalse(block, "R-WORLD: snow LAYERS only - a snow block is not scattered");
        helper.assertTrue(noItemsNear(helper), "no snowballs drop");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airShearsPlantsButNotCrops(GameTestHelper helper) {
        buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.POPPY);
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        helper.setBlock(new BlockPos(8, 0, 2), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(8, 1, 2), Blocks.WHEAT);
        BlockEditBudget budget = new BlockEditBudget(8);
        AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.UP, budget);
        AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, budget);
        AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.UP, budget);
        boolean crop = AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(8, 1, 2)), Direction.UP, budget);
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).isAir() && helper.getBlockState(new BlockPos(2, 2, 2)).isAir(),
                "both halves of tall grass go together");
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 2)).isAir(), "the flower is shorn");
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 2)).isAir(), "the leaves are shorn");
        helper.assertFalse(crop, "master spec 5.4 lists leaves, grass and flowers - not crops");
        helper.assertTrue(helper.getBlockState(new BlockPos(8, 1, 2)).is(Blocks.WHEAT), "the wheat stands");
        helper.assertTrue(noItemsNear(helper), "nothing drops");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airCutsOnlyTheWhitelistAndNeverStorage(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.IRON_BLOCK);
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.OBSIDIAN);
        helper.setBlock(new BlockPos(8, 1, 2), Blocks.CHEST);
        BlockEditBudget budget = new BlockEditBudget(8);
        boolean log = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.NORTH, budget);
        boolean iron = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.NORTH, budget);
        boolean obsidian = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.NORTH, budget);
        boolean chest = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(8, 1, 2)), Direction.NORTH, budget);
        helper.assertTrue(log && helper.getBlockState(new BlockPos(2, 1, 2)).isAir(), "timber is cut (spec: cuts stone or timber)");
        helper.assertFalse(iron, "metal is not air_cuttable");
        helper.assertFalse(obsidian, "obsidian is unbendable");
        helper.assertFalse(chest, "a block entity is never touched");
        helper.assertTrue(noItemsNear(helper), "nothing drops");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theGaleCoolsLavaToBasaltAndTheBudgetCapsEdits(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.LAVA);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.MAGMA_BLOCK);
        boolean lava = AirWorldEdit.coolLava(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.UP, new BlockEditBudget(4));
        boolean magma = AirWorldEdit.coolLava(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, new BlockEditBudget(4));
        helper.assertTrue(lava && helper.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.BASALT), "lava cools to basalt (R4B-MAGMA)");
        helper.assertTrue(magma && helper.getBlockState(new BlockPos(4, 1, 2)).is(Blocks.BASALT), "magma cools to basalt");

        for (int x = 2; x <= 6; x += 2) helper.setBlock(new BlockPos(x, 1, 6), Blocks.OAK_LOG);
        BlockEditBudget two = new BlockEditBudget(2);
        int cut = 0;
        for (int x = 2; x <= 6; x += 2) if (AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(x, 1, 6)), Direction.NORTH, two)) cut++;
        helper.assertTrue(cut == 2, "a budget of 2 cuts exactly two logs, cut " + cut);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aVetoedAirEditChangesNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(5, 1, 3), Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        BlockPos log = helper.absolutePos(new BlockPos(3, 1, 3));
        BlockPos camp = helper.absolutePos(new BlockPos(5, 1, 3));
        Consumer<BlockEvent.BreakEvent> breaks = e -> { if (e.getPos().equals(log)) e.setCanceled(true); };
        Consumer<BlockEvent.EntityPlaceEvent> places = e -> { if (e.getPos().equals(camp)) e.setCanceled(true); };
        boolean cut;
        boolean dowsed;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.BreakEvent.class, breaks);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.EntityPlaceEvent.class, places);
        try {
            cut = AirWorldEdit.cut(level, actor, log, Direction.NORTH, new BlockEditBudget(2));
            dowsed = AirWorldEdit.extinguish(level, actor, camp, Direction.UP, new BlockEditBudget(2));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(breaks);
            MinecraftForge.EVENT_BUS.unregister(places);
        }
        helper.assertFalse(cut, "a vetoed cut returns false");
        helper.assertFalse(dowsed, "a vetoed dowse returns false");
        helper.assertTrue(level.getBlockState(log).is(Blocks.OAK_LOG), "the log stands");
        helper.assertTrue(level.getBlockState(camp).getValue(BlockStateProperties.LIT), "the campfire still burns");
        helper.succeed();
    }
}
```

These run in Task 27. To prove red now, compile: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL - `AirWorldEdit` does not exist.

- [ ] **Step 3: The tag**

`src/main/resources/data/avatarbending/tags/blocks/air_cuttable.json` (ruling R4B-CUTTABLE; the
`tags/blocks` plural folder is the 1.20.1 name, verified in `client-extra.jar`):

```json
{
  "replace": false,
  "values": [
    "#minecraft:logs",
    "#minecraft:planks",
    "#minecraft:leaves",
    "#minecraft:wooden_slabs",
    "#minecraft:wooden_stairs",
    "#minecraft:wooden_fences",
    "#minecraft:saplings",
    "#minecraft:small_flowers",
    "#minecraft:tall_flowers",
    "minecraft:grass",
    "minecraft:tall_grass",
    "minecraft:fern",
    "minecraft:large_fern",
    "minecraft:dead_bush",
    "minecraft:vine",
    "minecraft:stone",
    "minecraft:cobblestone",
    "minecraft:mossy_cobblestone",
    "minecraft:sandstone",
    "minecraft:red_sandstone",
    "minecraft:granite",
    "minecraft:diorite",
    "minecraft:andesite",
    "minecraft:calcite",
    "minecraft:tuff"
  ]
}
```

- [ ] **Step 4: Implement `AirWorldEdit`**

`src/main/java/com/avatarbending/primitive/AirWorldEdit.java`:

```java
package com.avatarbending.primitive;

import com.avatarbending.AvatarBending;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Air's world edits (master spec 5.4 Air row; ruling R-WORLD; Plan 4B). Air "deliberately does the
 * least permanent terrain change": it puts out fire, blows out candles and campfires, scatters snow
 * layers, shears leaves/grass/flowers, cuts the {@link #AIR_CUTTABLE} whitelist (air blades and the
 * air wheel - "cuts stone or timber", spec abilities 11 and 14) and, in Breath of Wind's gale, cools
 * lava and magma to basalt (ruling R4B-MAGMA).
 *
 * <p>Every method reuses {@link FireWorldEdit}'s place/break routine unchanged (ruling
 * R4B-WORLDEDIT-ACCESS): capture -> set -> Forge place/break event with the bender as actor ->
 * restore on veto; block entities and the unbendable list are skipped; the per-cast
 * {@link BlockEditBudget} is charged per attempt; nothing drops. {@code face} is the real hit face
 * when the caller has one; path and area samples (not ray hits) pass {@link Direction#UP}.
 */
public final class AirWorldEdit {
    /** {@code avatarbending:air_cuttable} (data/avatarbending/tags/blocks/air_cuttable.json). */
    public static final TagKey<Block> AIR_CUTTABLE = TagKey.create(Registries.BLOCK,
            new ResourceLocation(AvatarBending.MODID, "air_cuttable"));

    private AirWorldEdit() {}

    /** Fire -> air; a lit candle, candle cake or campfire -> LIT=false (the campfire keeps its block entity). */
    public static boolean extinguish(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                     BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (state.is(BlockTags.FIRE)) return FireWorldEdit.breakBlock(level, actor, pos, state, budget);
        boolean lightable = state.is(BlockTags.CANDLES) || state.is(BlockTags.CANDLE_CAKES) || state.is(BlockTags.CAMPFIRES);
        if (!lightable || !state.hasProperty(BlockStateProperties.LIT) || !state.getValue(BlockStateProperties.LIT)) return false;
        return FireWorldEdit.place(level, actor, pos, face, state.setValue(BlockStateProperties.LIT, false), budget);
    }

    /** One snow layer blown away: n layers become n-1, the last layer becomes air. Snow BLOCKS are not layers. */
    public static boolean scatterSnow(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                      BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.SNOW)) return false;
        int layers = state.getValue(SnowLayerBlock.LAYERS);
        if (layers <= 1) return FireWorldEdit.breakBlock(level, actor, pos, state, budget);
        return FireWorldEdit.place(level, actor, pos, face, state.setValue(SnowLayerBlock.LAYERS, layers - 1), budget);
    }

    /** "Gale slice shears leaves, grass and flowers" (master spec 5.4) - never crops. */
    public static boolean shear(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        boolean plant = state.is(BlockTags.LEAVES) || state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.TALL_FLOWERS)
                || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN) || state.is(Blocks.DEAD_BUSH);
        if (!plant) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, state, budget);
    }

    /** Air blades / air wheel: removes an {@link #AIR_CUTTABLE} block, nothing dropped. */
    public static boolean cut(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                              BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(AIR_CUTTABLE)) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, state, budget);
    }

    /** Breath of Wind's gale: lava (source or flowing) and magma blocks become basalt (R4B-MAGMA). */
    public static boolean coolLava(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                   BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.LAVA) && !state.is(Blocks.MAGMA_BLOCK)) return false;
        return FireWorldEdit.place(level, actor, pos, face, Blocks.BASALT.defaultBlockState(), budget);
    }
}
```

- [ ] **Step 5: Build** - `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`.
Expected: BUILD SUCCESSFUL; existing `FireWorldEditGameTests` unaffected (no behaviour change);
`ClientBoundaryTest` PASS.

- [ ] **Step 6: Sabotage lines for Task 27** (record in the task report):
`airPutsOutFireCandlesAndCampfires` <- in `extinguish`, delete the `BlockTags.FIRE` line;
`airScattersSnowLayersOneAtATimeButNotSnowBlocks` <- change `layers <= 1` to `layers <= 3`;
`airShearsPlantsButNotCrops` <- add `|| state.is(BlockTags.CROPS)` to `plant`;
`airCutsOnlyTheWhitelistAndNeverStorage` <- in `cut`, replace `!state.is(AIR_CUTTABLE)` with `state.isAir()`;
`theGaleCoolsLavaToBasaltAndTheBudgetCapsEdits` <- in `coolLava`, delete `!state.is(Blocks.MAGMA_BLOCK) &&` ... (makes magma fail);
`aVetoedAirEditChangesNothing` <- in `FireWorldEdit.breakBlock` comment out `if (MinecraftForge.EVENT_BUS.post(event)) return false;`.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/FireWorldEdit.java src/main/java/com/avatarbending/primitive/AirWorldEdit.java src/main/resources/data/avatarbending/tags/blocks/air_cuttable.json src/main/java/com/avatarbending/gametest/air/AirWorldEditGameTests.java
git commit -m "feat(air): AirWorldEdit (extinguish, snow, shear, cut, cool lava) on FireWorldEdit's vetoable routine

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Task 4: `PushMath`, `ConeSampler`, `AirForce`, `AirVfx` and the AIR ramp

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/bending/PushMath.java`
- Create: `src/main/java/com/avatarbending/core/air/bending/ConeSampler.java`
- Create: `src/main/java/com/avatarbending/ability/air/AirForce.java`
- Replace: `src/main/java/com/avatarbending/ability/air/AirVfx.java` (the Task 2 skeleton)
- Modify: `src/main/java/com/avatarbending/primitive/VfxRamp.java` (append `AIR(10)`; ledger)
- Test: `src/test/java/com/avatarbending/core/air/bending/PushMathTest.java`
- Test: `src/test/java/com/avatarbending/core/air/bending/ConeSamplerTest.java`
- Test: `src/test/java/com/avatarbending/ability/air/AirVfxTest.java`

**Interfaces:**
- Produces: `PushMath.radial, along, falloff, deflect, redirect, swirl, add, normalize`;
  `ConeSampler.blockCentres(apex, dir, range, halfAngleDegrees) -> List<TargetingMath.Vec>` (nearest first);
  `AirForce.push, deflect, redirectAlong, returnToSender, along, radial, isOwnedBy, looseInCone, looseNear, incomingNear`;
  `AirVfx.puff, fizzle, flight, impact, gust, ring, column, shell, crescent, stream, funnel, headSphere, keepAlive`;
  `VfxRamp.AIR`.

- [ ] **Step 1: Write the failing tests**

`src/test/java/com/avatarbending/core/air/bending/PushMathTest.java`:

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PushMathTest {
    private static final double E = 1e-9;

    @Test
    void radialPushesHorizontallyAwayWithLift() {
        Vec v = PushMath.radial(new Vec(0, 0, 0), new Vec(3, 5, 4), 1.0, 0.2);
        assertEquals(0.6, v.x(), E);
        assertEquals(0.2, v.y(), E);
        assertEquals(0.8, v.z(), E);
        Vec above = PushMath.radial(new Vec(0, 0, 0), new Vec(0, 2, 0), 1.0, 0.2);
        assertEquals(0.0, above.x(), E);
        assertTrue(above.y() > 0.2, "straight above the centre is blown upward");
    }

    @Test
    void falloffIsLinearAndClamped() {
        assertEquals(1.0, PushMath.falloff(0, 4), E);
        assertEquals(0.5, PushMath.falloff(2, 4), E);
        assertEquals(0.0, PushMath.falloff(9, 4), E);
        assertEquals(0.0, PushMath.falloff(1, 0), E);
    }

    @Test
    void deflectReflectsOnlyTheApproachingComponent() {
        // A projectile at +X of the shield centre flying toward it (-X) is turned back out (+X).
        Vec out = PushMath.deflect(new Vec(-1, 0, 0.5), new Vec(2, 0, 0));
        assertEquals(1.0, out.x(), E);
        assertEquals(0.5, out.z(), E, "the sideways component is kept: pushed aside, not stopped (spec 3)");
        // Already leaving: untouched.
        Vec leaving = new Vec(1, 0, 0);
        assertEquals(leaving, PushMath.deflect(leaving, new Vec(2, 0, 0)));
    }

    @Test
    void redirectKeepsSpeedAndAims() {
        Vec v = PushMath.redirect(new Vec(0, 0, 2), new Vec(0, 0, 0), new Vec(3, 0, 4));
        assertEquals(2.0, v.length(), 1e-9);
        assertEquals(1.2, v.x(), 1e-9);
        assertEquals(1.6, v.z(), 1e-9);
    }

    @Test
    void swirlIsCounterClockwiseFromAboveAndPullsToTheRing() {
        // At +X of the axis, counter-clockwise seen from above (+Y) is toward -Z.
        Vec s = PushMath.swirl(new Vec(0, 0, 0), new Vec(4, 0, 0), 0.5, 2.0, 0.1, 0.05);
        assertTrue(s.z() < 0, "tangential toward -Z at +X");
        assertTrue(s.x() < 0, "outside the ring: pulled inward");
        assertEquals(0.05, s.y(), E);
    }

    @Test
    void nonFiniteInputIsZero() {
        assertEquals(Vec.ZERO, PushMath.radial(new Vec(Double.NaN, 0, 0), new Vec(1, 0, 0), 1, 0));
        assertEquals(Vec.ZERO, PushMath.along(new Vec(0, 0, 0), 1, 0));
    }
}
```

`src/test/java/com/avatarbending/core/air/bending/ConeSamplerTest.java`:

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.primitive.TargetingMath.Vec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConeSamplerTest {
    @Test
    void everyCentreIsABlockCentreInsideTheCone() {
        Vec apex = new Vec(0.5, 64.5, 0.5);
        Vec dir = new Vec(0, 0, 1);
        List<Vec> pts = ConeSampler.blockCentres(apex, dir, 8, 30);
        assertFalse(pts.isEmpty());
        for (Vec p : pts) {
            assertTrue(TargetingMath.inCone(apex, dir, p, 8, 30), "outside: " + p);
            assertEquals(0.5, p.x() - Math.floor(p.x()), 1e-9, "a block centre");
        }
        assertTrue(pts.contains(new Vec(0.5, 64.5, 4.5)), "the block straight ahead is included");
    }

    @Test
    void theConeWidensWithDistanceAndNearestComesFirst() {
        List<Vec> pts = ConeSampler.blockCentres(new Vec(0.5, 0.5, 0.5), new Vec(1, 0, 0), 8, 30);
        long near = pts.stream().filter(p -> p.x() < 2.6).count();
        long far = pts.stream().filter(p -> p.x() > 6).count();
        assertTrue(far > near, "more blocks far away than near (" + near + " vs " + far + ")");
        for (int i = 1; i < pts.size(); i++) {
            assertTrue(dist2(pts.get(i - 1)) <= dist2(pts.get(i)) + 1e-9, "sorted nearest first (edits budget the near blocks first)");
        }
    }

    @Test
    void theCountIsBounded() {
        assertTrue(ConeSampler.blockCentres(new Vec(0, 0, 0), new Vec(0, 1, 0), 64, 89).size() <= ConeSampler.MAX_POINTS);
    }

    private static double dist2(Vec p) {
        double dx = p.x() - 0.5, dy = p.y() - 0.5, dz = p.z() - 0.5;
        return dx * dx + dy * dy + dz * dz;
    }
}
```

`src/test/java/com/avatarbending/ability/air/AirVfxTest.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirVfxTest {
    @Test
    void airLooksLikeAirNotFire() {
        for (VfxSpec spec : new VfxSpec[] {
                AirVfx.puff(Vec3.ZERO, new Vec3(0, 0, 1), 1f), AirVfx.impact(Vec3.ZERO, 1f),
                AirVfx.gust(Vec3.ZERO, new Vec3(1, 0, 0), 8f, 30f, 1f), AirVfx.ring(Vec3.ZERO, 4f, 1f)}) {
            assertTrue(spec.heatSources().isEmpty(), "air never adds heat haze or bloom");
            for (VfxSpec.Emitter e : spec.emitters()) {
                if (VfxSpec.FLAME_EMBER.equals(e.sprite())) assertEquals(VfxRamp.AIR, e.ramp(), "wisps use the AIR ramp");
            }
            for (VfxSpec.Ribbon r : spec.ribbons()) assertEquals(VfxRamp.AIR, r.ramp());
        }
    }

    @Test
    void sustainedSpecsKeepPerTickCountsSmall() {
        // VfxSpec: a sustained emitter's base count is PER CLIENT TICK - keep it 1..6.
        for (VfxSpec spec : new VfxSpec[] {AirVfx.column(1.5f, 6f, 1f), AirVfx.shell(1.5f, 1f),
                AirVfx.flight(com.avatarbending.entity.air.AirProjectileConstruct.Shape.WAKE, 1f, 2f)}) {
            for (VfxSpec.Emitter e : spec.emitters()) assertTrue(e.baseCount() <= 6, "per-tick count " + e.baseCount());
        }
    }

    @Test
    void theAirRampFadesInAndOutAndIsPale() {
        float[] mid = VfxRamp.AIR.ramp().sample(0.3f);
        assertTrue(mid[0] > 0.8f && mid[1] > 0.8f && mid[2] > 0.9f, "near white");
        assertTrue(mid[3] < 0.5f, "low alpha: moving air, not light");
        assertSame(VfxRamp.AIR, VfxRamp.byWireId(10), "wire id 10 (R4B-RAMP)");
    }
}
```

(`AirVfxTest` references `AirProjectileConstruct.Shape`, which Step 7 creates as a skeleton.)

- [ ] **Step 2: Run the tests - they must fail**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.bending.PushMathTest" --tests "com.avatarbending.core.air.bending.ConeSamplerTest" --tests "com.avatarbending.ability.air.AirVfxTest" --console=plain`
Expected: FAIL - compilation (`PushMath`, `ConeSampler`, `VfxRamp.AIR`, `AirVfx.flight`... do not exist).

- [ ] **Step 3: `PushMath` (pure)**

`src/main/java/com/avatarbending/core/air/bending/PushMath.java`:

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;

/**
 * The vectors of moving air (Plan 4B). Pure; non-finite input gives {@link Vec#ZERO}.
 * Conventions: +Y up; "counter-clockwise" is seen from above, the Air Nomad spiral.
 */
public final class PushMath {
    private PushMath() {}

    public static Vec add(Vec a, Vec b) { return new Vec(a.x() + b.x(), a.y() + b.y(), a.z() + b.z()); }

    public static Vec normalize(Vec v) {
        if (!v.isFinite()) return Vec.ZERO;
        double l = v.length();
        return l < 1e-12 ? Vec.ZERO : v.scale(1.0 / l);
    }

    /** Horizontal push away from {@code centre} plus {@code lift}; directly above/below it blows straight up. */
    public static Vec radial(Vec centre, Vec target, double strength, double lift) {
        if (!centre.isFinite() || !target.isFinite() || !Double.isFinite(strength) || !Double.isFinite(lift)) return Vec.ZERO;
        double dx = target.x() - centre.x();
        double dz = target.z() - centre.z();
        double h = Math.hypot(dx, dz);
        if (h < 1e-6) return new Vec(0, lift + strength * 0.5, 0);
        return new Vec(dx / h * strength, lift, dz / h * strength);
    }

    /** Along {@code dir} (normalised) at {@code strength}, plus {@code lift} upward. */
    public static Vec along(Vec dir, double strength, double lift) {
        Vec n = normalize(dir);
        if (n.equals(Vec.ZERO) || !Double.isFinite(strength) || !Double.isFinite(lift)) return Vec.ZERO;
        return new Vec(n.x() * strength, n.y() * strength + lift, n.z() * strength);
    }

    /** 1 at the centre, 0 at and beyond {@code radius}; 0 for a non-positive radius. */
    public static double falloff(double distance, double radius) {
        if (!(radius > 0) || !Double.isFinite(distance)) return 0.0;
        return Math.max(0.0, Math.min(1.0, 1.0 - distance / radius));
    }

    /**
     * A shield's deflection: reflects only the component of {@code velocity} that approaches the
     * centre ({@code centreToProjectile} points from the centre to the projectile). Pushed aside,
     * not stopped (spec 3, Air Shield). A receding projectile is returned unchanged.
     */
    public static Vec deflect(Vec velocity, Vec centreToProjectile) {
        Vec n = normalize(centreToProjectile);
        if (!velocity.isFinite() || n.equals(Vec.ZERO)) return velocity;
        double approach = velocity.dot(n);
        if (approach >= 0) return velocity;
        return add(velocity, n.scale(-2.0 * approach));
    }

    /** {@code velocity}'s speed, aimed from {@code from} at {@code target}. */
    public static Vec redirect(Vec velocity, Vec from, Vec target) {
        Vec dir = normalize(target.minus(from));
        if (dir.equals(Vec.ZERO) || !velocity.isFinite()) return velocity;
        return dir.scale(velocity.length());
    }

    /**
     * A vortex: tangential (counter-clockwise from above) at {@code tangential}, plus a pull of
     * {@code pull} toward the ring at {@code ringRadius} (inward outside it, outward inside it), plus
     * {@code lift}.
     */
    public static Vec swirl(Vec centre, Vec point, double tangential, double ringRadius, double pull, double lift) {
        if (!centre.isFinite() || !point.isFinite()) return Vec.ZERO;
        double dx = point.x() - centre.x();
        double dz = point.z() - centre.z();
        double h = Math.hypot(dx, dz);
        if (h < 1e-6) return new Vec(0, lift, 0);
        double ux = dx / h, uz = dz / h;
        // Counter-clockwise seen from +Y: the tangent at (ux, uz) is (uz, -ux).
        double tx = uz * tangential, tz = -ux * tangential;
        double radial = (ringRadius - h) > 0 ? pull : -pull;
        return new Vec(tx + ux * radial, lift, tz + uz * radial);
    }
}
```

Check the tangent: at `(ux, uz) = (1, 0)` the tangent is `(0, -1)` - toward -Z, as the test expects.

- [ ] **Step 4: `ConeSampler` (pure)**

`src/main/java/com/avatarbending/core/air/bending/ConeSampler.java`:

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.primitive.TargetingMath.Vec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The blocks a gust cone fills, for area world edits (Breath of Wind's gale): the centre of every
 * block whose centre lies inside the cone, nearest first so a per-cast edit budget is spent on the
 * near blocks. These are VOLUMETRIC samples, not ray hits, so callers may floor them with
 * BlockPos.containing (CONTROLLER_RULES 7 is about seeding from a ray hit). Pure. Bounded.
 */
public final class ConeSampler {
    public static final int MAX_POINTS = 512;
    /** Hard bound on the scanned box (blocks per axis from the apex). */
    public static final int MAX_REACH = 24;

    private ConeSampler() {}

    public static List<Vec> blockCentres(Vec apex, Vec dir, double range, double halfAngleDegrees) {
        List<Vec> out = new ArrayList<>();
        if (!apex.isFinite() || !dir.isFinite() || !(range > 0) || PushMath.normalize(dir).equals(Vec.ZERO)) return out;
        int reach = (int) Math.ceil(Math.min(range, MAX_REACH));
        int ax = (int) Math.floor(apex.x()), ay = (int) Math.floor(apex.y()), az = (int) Math.floor(apex.z());
        for (int x = ax - reach; x <= ax + reach; x++) {
            for (int y = ay - reach; y <= ay + reach; y++) {
                for (int z = az - reach; z <= az + reach; z++) {
                    Vec c = new Vec(x + 0.5, y + 0.5, z + 0.5);
                    if (TargetingMath.inCone(apex, dir, c, range, halfAngleDegrees)) out.add(c);
                }
            }
        }
        out.sort(Comparator.comparingDouble(c -> c.minus(apex).length()));
        return out.size() > MAX_POINTS ? new ArrayList<>(out.subList(0, MAX_POINTS)) : out;
    }
}
```

- [ ] **Step 5: `VfxRamp.AIR`**

In `src/main/java/com/avatarbending/primitive/VfxRamp.java`, change the `SMOKE` constant's closing
`)));` to `))),` and append, before `private final int wireId;`:

```java
    /** Airbending (Plan 4B, ruling R4B-RAMP): near-white with low alpha, so additive wisps and
     *  ribbons read as moving air rather than light. Wire id 10: fire owns 0-3; 4-9 are left free
     *  for the water and earth plans so parallel merges cannot collide on an id. */
    AIR(10, new ColorRamp(
            new ColorRamp.Stop(0.00f, 0.95f, 0.97f, 1.00f, 0.00f),
            new ColorRamp.Stop(0.15f, 0.92f, 0.95f, 1.00f, 0.35f),
            new ColorRamp.Stop(0.60f, 0.86f, 0.91f, 0.98f, 0.22f),
            new ColorRamp.Stop(1.00f, 0.80f, 0.86f, 0.95f, 0.00f)));
```

Ledger: `4B shared-file touch: VfxRamp +AIR(10)`. The existing `VfxRampTest` (well-formed, unique
wire ids) must stay green.

- [ ] **Step 6: `AirVfx`** (replace the skeleton)

`src/main/java/com/avatarbending/ability/air/AirVfx.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * How air looks, as data (VfxSpec seam, master spec 5.2). Air is never fire: no heat sources,
 * vanilla cloud/poof sprites for the visible puffs, the AIR ramp for wisps and ribbons (master spec 6:
 * "air currents are continuous shapes"). Pure apart from Vec3/ResourceLocation, like FireProjectileVfx.
 * Sustained specs keep per-tick counts at 1..6 (VfxSpec contract).
 */
public final class AirVfx {
    public static final ResourceLocation CLOUD = new ResourceLocation("minecraft", "cloud");
    public static final ResourceLocation POOF = new ResourceLocation("minecraft", "poof");
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private AirVfx() {}

    /** The cast moment (R4B-ANIM): a breath of cloud and wisps leaving the hand/foot/mouth. One-shot. */
    public static VfxSpec puff(Vec3 at, Vec3 dir, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(at, d, 25f).sprite(CLOUD).radius(0.05f)
                        .count(3 + Math.round(p * 4f)).speed(0.12f + 0.1f * p).lifetime(10))
                .emitter(VfxSpec.Emitter.cone(at, d, 35f).ramp(VfxRamp.AIR).radius(0.05f)
                        .count(4 + Math.round(p * 4f)).speed(0.18f + 0.1f * p).scale(0.6f + 0.3f * p)
                        .turbulence(0.25f).lifetime(12).emissive(0.2f))
                .build();
    }

    /** A misfire (R-SPIRIT): a small dying puff. One-shot. */
    public static VfxSpec fizzle(Vec3 at) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.1f).sprite(POOF).count(3).speed(0.02f).lifetime(8))
                .build();
    }

    /** A travelling current's body, ANCHORED and sustained (offsets from the construct). */
    public static VfxSpec flight(AirProjectileConstruct.Shape shape, float power, float halfWidth) {
        float p = clamp(power);
        float w = Math.min(4f, 0.2f + halfWidth + 0.2f * p);
        float jitter = Math.min(2f, 0.1f + 0.5f * halfWidth);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(Vec3.ZERO).ramp(VfxRamp.AIR).radius(jitter)
                        .count(1 + Math.round(p * 2f)).speed(0.02f).scale(0.6f + 0.4f * p)
                        .turbulence(shape == AirProjectileConstruct.Shape.BALL ? 0.5f : 0.3f).lifetime(8).emissive(0.2f))
                .ribbon(VfxSpec.Ribbon.anchorTrail(6, w, 10, VfxRamp.AIR, 0.7f))
                .build();
    }

    /** Where a current spends itself. One-shot. */
    public static VfxSpec impact(Vec3 at, float power) {
        float p = clamp(power);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(at, 0.2f).sprite(POOF).count(5 + Math.round(p * 6f)).speed(0.08f).lifetime(10))
                .emitter(VfxSpec.Emitter.sphere(at, 0.3f).ramp(VfxRamp.AIR).count(6).speed(0.1f).turbulence(0.3f).lifetime(12).emissive(0.2f))
                .build();
    }

    /** A gust cone from {@code from} along {@code dir}: cloud spray plus a curved ribbon. One-shot. */
    public static VfxSpec gust(Vec3 from, Vec3 dir, float range, float halfAngle, float power) {
        float p = clamp(power);
        Vec3 d = safe(dir);
        List<Vec3> arc = VfxSpec.Ribbon.arc(from, from.add(d.scale(range)), 0.3, 8);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(from, d, halfAngle).sprite(CLOUD).count(8 + Math.round(p * 8f))
                        .speed(Math.min(2f, range / 12f)).lifetime(12))
                .ribbon(new VfxSpec.Ribbon(arc, 0.4f + 0.6f * p, 14, VfxRamp.AIR, 0.8f))
                .build();
    }

    /** An outward shockwave ring on the ground plane (Air Bomb, Twisting Wind). One-shot. */
    public static VfxSpec ring(Vec3 centre, float radius, float power) {
        float p = clamp(power);
        float r = Math.min(16f, Math.max(0.2f, radius * 0.3f));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(centre, UP, r).ramp(VfxRamp.AIR).count(24 + Math.round(p * 24f))
                        .speed(0.25f + 0.2f * p).turbulence(0.2f).lifetime(14).emissive(0.2f))
                .emitter(VfxSpec.Emitter.ring(centre, UP, r).sprite(CLOUD).count(12).speed(0.3f).lifetime(12))
                .build();
    }

    /** A spinning column (spout, tornado, scooter sphere base), ANCHORED and sustained. */
    public static VfxSpec column(float radius, float height, float power) {
        float r = Math.max(0.2f, Math.min(8f, radius));
        float h = Math.max(0.5f, Math.min(16f, height));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.ring(new Vec3(0, 0.1, 0), UP, r).sprite(CLOUD).count(2).speed(0.05f).lifetime(10))
                .emitter(VfxSpec.Emitter.ring(new Vec3(0, h * 0.5, 0), UP, r * 0.8f).ramp(VfxRamp.AIR).count(2)
                        .speed(0.05f).turbulence(0.35f).lifetime(10).emissive(0.2f))
                .emitter(VfxSpec.Emitter.ring(new Vec3(0, h, 0), UP, r * 0.6f).ramp(VfxRamp.AIR).count(1)
                        .speed(0.05f).turbulence(0.35f).lifetime(10).emissive(0.2f))
                .build();
    }

    /** A wrapping shell around a body (shield, cocoon, wheel, spirit), ANCHORED and sustained. */
    public static VfxSpec shell(float radius, float power) {
        float r = Math.max(0.3f, Math.min(6f, radius));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(new Vec3(0, 1, 0), r).ramp(VfxRamp.AIR).count(2).speed(0.02f)
                        .turbulence(0.4f).lifetime(10).emissive(0.2f))
                .emitter(VfxSpec.Emitter.point(new Vec3(0, 1, 0)).sprite(CLOUD).radius(r * 0.5f).count(1).speed(0.01f).lifetime(8))
                .build();
    }

    /** The edge-on crescent of Air Swipe / a staff blade at the cast. One-shot ribbon. */
    public static VfxSpec crescent(Vec3 centre, Vec3 dir, float halfWidth, float power) {
        Vec3 d = safe(dir);
        Vec3 side = new Vec3(-d.z, 0, d.x);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
        float w = Math.max(0.3f, Math.min(6f, halfWidth));
        List<Vec3> arc = VfxSpec.Ribbon.arc(centre.subtract(side.scale(w)), centre.add(side.scale(w)), w * 0.4, 10);
        return VfxSpec.builder().ribbon(new VfxSpec.Ribbon(arc, 0.35f + 0.3f * clamp(power), 8, VfxRamp.AIR, 1.0f)).build();
    }

    /** A held stream from the body along {@code dir} (sustained push, breath, returning wind), ANCHORED; re-aim with update(). */
    public static VfxSpec stream(Vec3 dir, float range, float halfAngle) {
        Vec3 d = safe(dir);
        Vec3 mouth = new Vec3(0, 1.4, 0).add(d.scale(0.5));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(mouth, d, Math.max(1f, Math.min(90f, halfAngle))).sprite(CLOUD).count(2)
                        .speed(Math.min(2f, range / 10f)).lifetime(10))
                .emitter(VfxSpec.Emitter.cone(mouth, d, Math.max(1f, Math.min(90f, halfAngle))).ramp(VfxRamp.AIR).count(2)
                        .speed(Math.min(2f, range / 8f)).turbulence(0.3f).lifetime(10).emissive(0.2f))
                .build();
    }

    /** The directed funnel's spiral barrel along {@code axis}, ANCHORED to the funnel construct; re-aim with update(). */
    public static VfxSpec funnel(Vec3 axis, float length) {
        Vec3 a = safe(axis);
        float l = Math.max(1f, Math.min(8f, length));
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.line(a.scale(-l / 2), a.scale(l / 2)).ramp(VfxRamp.AIR).radius(0.4f).count(3)
                        .speed(0.15f).turbulence(0.45f).lifetime(10).emissive(0.2f))
                .emitter(VfxSpec.Emitter.ring(a.scale(l / 2), a, 0.6f).sprite(CLOUD).count(1).speed(0.05f).lifetime(8))
                .build();
    }

    /** The ball of air around a head (Yangchen). One-shot, inward wisps. */
    public static VfxSpec headSphere(Vec3 head) {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(head, 0.5f).ramp(VfxRamp.AIR).count(10).speed(-0.02f)
                        .turbulence(0.3f).lifetime(16).emissive(0.2f))
                .build();
    }

    /** Renews a long sustained effect before the client's 10-second idle expiry (VfxHandle contract). */
    public static void keepAlive(VfxHandle handle, VfxSpec spec, int age) {
        if (handle != null && !handle.isStopped() && age > 0 && age % 100 == 0) handle.update(spec);
    }

    private static Vec3 safe(Vec3 v) { return v.lengthSqr() < 1e-8 ? UP : v.normalize(); }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
```

- [ ] **Step 7: `AirForce`**

`src/main/java/com/avatarbending/ability/air/AirForce.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.PushMath;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.primitive.TargetingMath.Vec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Air moves things (master spec 5.4: "pushes entities, items and projectiles"). Every push goes
 * through here so the temple hooks (4C), "people unused to fighting air" (4A) and knockback
 * resistance are applied the same way everywhere. Server side only.
 */
public final class AirForce {
    private AirForce() {}

    public static Vec3 along(Vec3 dir, double strength, double lift) { return v3(PushMath.along(v(dir), strength, lift)); }

    public static Vec3 radial(Vec3 centre, Vec3 target, double strength, double lift) {
        return v3(PushMath.radial(v(centre), v(target), strength, lift));
    }

    /**
     * Adds {@code impulse} to {@code target}'s motion. A temple mechanism that consumes the hit (the
     * 4C airball) takes it instead. Living targets resist by their knockback resistance and are
     * reported to 4A's encounter hook. @return whether anything moved or a mechanism took the hit.
     */
    public static boolean push(@Nullable ServerPlayer bender, Entity target, Vec3 impulse, AirLinks.Hit kind) {
        if (target == bender || !target.isAlive() || target.isSpectator()) return false;
        if (bender != null && AirLinks.templeEntity(target, impulse, bender)) return true;
        Vec3 v = impulse;
        if (target instanceof LivingEntity living) {
            double resist = living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            v = v.scale(Math.max(0.0, 1.0 - resist));
            if (bender != null) AirLinks.onHitLiving(bender, living);
        }
        if (v.lengthSqr() < 1e-8) return false;
        setVelocity(target, target.getDeltaMovement().add(v));
        return true;
    }

    /** Loose things (items, projectiles, falling blocks, the 4C airball - not living, not constructs) inside a cone from the eye. */
    public static List<Entity> looseInCone(ServerPlayer p, double range, double halfAngle) {
        Vec apex = v(p.getEyePosition());
        Vec axis = v(p.getLookAngle());
        return p.level().getEntities(p, new AABB(p.getEyePosition(), p.getEyePosition()).inflate(range),
                e -> isLoose(e) && TargetingMath.inCone(apex, axis, v(e.getBoundingBox().getCenter()), range, halfAngle));
    }

    /** Loose things within {@code radius} of {@code centre}. */
    public static List<Entity> looseNear(ServerLevel level, Vec3 centre, double radius, @Nullable Entity exclude) {
        return level.getEntities(exclude, new AABB(centre, centre).inflate(radius),
                e -> isLoose(e) && e.getBoundingBox().getCenter().distanceToSqr(centre) <= radius * radius);
    }

    /** Projectiles and other benders' constructs within {@code radius} of {@code centre} (shield, cocoon, vortex). */
    public static List<Entity> incomingNear(ServerLevel level, Vec3 centre, double radius, ServerPlayer bender) {
        return level.getEntities(bender, new AABB(centre, centre).inflate(radius),
                e -> e.isAlive() && (e instanceof Projectile || e instanceof BendingConstruct) && !isOwnedBy(e, bender)
                        && e.getBoundingBox().getCenter().distanceToSqr(centre) <= radius * radius);
    }

    private static boolean isLoose(Entity e) {
        return e.isAlive() && !e.isSpectator() && !(e instanceof LivingEntity) && !(e instanceof BendingConstruct);
    }

    /** True if {@code e} was thrown or cast by {@code player}. */
    public static boolean isOwnedBy(Entity e, ServerPlayer player) {
        if (e instanceof Projectile p) return p.getOwner() == player;
        if (e instanceof BendingConstruct c) return player.getUUID().equals(c.ownerId());
        return false;
    }

    /**
     * Air Shield / cocoon / vortex (ruling R4B-DEFLECT): a vanilla projectile approaching
     * {@code centre} is turned aside; another bender's air current is sent away; any other bending
     * construct is dispersed. The bender's own things are never touched.
     */
    public static boolean deflect(@Nullable ServerPlayer bender, Entity e, Vec3 centre) {
        if (bender != null && isOwnedBy(e, bender)) return false;
        Vec3 away = e.position().subtract(centre);
        if (e instanceof AirProjectileConstruct air) {
            air.redirect(away.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : away, bender);
            return true;
        }
        if (e instanceof BendingConstruct) {
            e.discard();
            return true;
        }
        if (!(e instanceof Projectile)) return false;
        Vec before = v(e.getDeltaMovement());
        Vec after = PushMath.deflect(before, v(away));
        if (after.equals(before)) return false;
        setVelocity(e, v3(after));
        return true;
    }

    /** Air Swipe's crescent: a crossing projectile is sent along {@code direction} at its own speed, now the bender's. */
    public static boolean redirectAlong(@Nullable ServerPlayer bender, Entity e, Vec3 direction) {
        if (bender != null && isOwnedBy(e, bender)) return false;
        if (e instanceof AirProjectileConstruct air) {
            air.redirect(direction, bender);
            return true;
        }
        if (!(e instanceof Projectile p)) return false;
        double speed = Math.max(0.6, e.getDeltaMovement().length());
        setVelocity(e, direction.normalize().scale(speed));
        if (bender != null) p.setOwner(bender);
        return true;
    }

    /**
     * Air Swipe's R, returning wind, aircupressure's catch: sends a projectile back at whoever threw
     * it (or straight back), owned by the bender from now on.
     */
    public static boolean returnToSender(ServerPlayer bender, Entity e) {
        if (isOwnedBy(e, bender)) return false;
        Entity sender = null;
        if (e instanceof Projectile p) sender = p.getOwner();
        else if (e instanceof BendingConstruct c && c.ownerId() != null && e.level() instanceof ServerLevel sl) sender = sl.getEntity(c.ownerId());
        Vec3 heading = sender != null && sender.isAlive() && sender.distanceToSqr(e) < 48 * 48
                ? sender.getBoundingBox().getCenter().subtract(e.position())
                : e.getDeltaMovement().scale(-1);
        if (heading.lengthSqr() < 1e-8) heading = bender.getLookAngle();
        if (e instanceof AirProjectileConstruct air) {
            air.redirect(heading, bender);
            return true;
        }
        if (e instanceof BendingConstruct) {
            e.discard();
            return true;
        }
        if (!(e instanceof Projectile p)) return false;
        double speed = Math.max(0.6, e.getDeltaMovement().length());
        setVelocity(e, heading.normalize().scale(speed));
        p.setOwner(bender);
        return true;
    }

    /** Sets motion so it reaches clients (hurtMarked) and so fireballs keep their new heading (power). */
    private static void setVelocity(Entity e, Vec3 v) {
        e.setDeltaMovement(v);
        if (e instanceof AbstractHurtingProjectile hp) {
            Vec3 n = v.lengthSqr() > 1e-12 ? v.normalize() : Vec3.ZERO;
            hp.xPower = n.x * 0.1;
            hp.yPower = n.y * 0.1;
            hp.zPower = n.z * 0.1;
        }
        e.hasImpulse = true;
        e.hurtMarked = true;
    }

    static Vec v(Vec3 v) { return new Vec(v.x, v.y, v.z); }

    static Vec3 v3(Vec v) { return new Vec3(v.x(), v.y(), v.z()); }
}
```

`AirForce` references `AirProjectileConstruct.redirect` (Task 5). As in Task 2, create a minimal
compiling skeleton of `entity/air/AirProjectileConstruct.java` now
(`public class AirProjectileConstruct extends BendingConstruct { public enum Shape { PACKET, BULLET, BALL, CRESCENT, BLADE, WAKE } ... public void redirect(Vec3 d, ServerPlayer o) {} protected void constructTick() { discard(); } }`
with the `(EntityType, Level)` constructor) - Task 5 replaces it wholesale.

- [ ] **Step 8: Run the pure tests - they must pass; then the build**

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL; `PushMathTest` 6/6, `ConeSamplerTest` 3/3, `AirVfxTest` 3/3,
`VfxRampTest` green, `ClientBoundaryTest` green.

- [ ] **Step 9: Prove they can fail**
(0) `AirVfx.puff`: change the wisp emitter's `.ramp(VfxRamp.AIR)` to `.ramp(VfxRamp.FIRE)` -> `airLooksLikeAirNotFire` FAILS.
(a) `PushMath.deflect`: change `if (approach >= 0) return velocity;` to `if (approach > 1) return velocity;` -> `deflectReflectsOnlyTheApproachingComponent` FAILS (the receding case).
(b) `PushMath.swirl`: swap the tangent to `(-uz, ux)` -> `swirlIsCounterClockwiseFromAboveAndPullsToTheRing` FAILS.
(c) `ConeSampler.blockCentres`: delete the `out.sort(...)` line -> `theConeWidensWithDistanceAndNearestComesFirst` FAILS.
Restore each.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/bending/PushMath.java src/main/java/com/avatarbending/core/air/bending/ConeSampler.java src/main/java/com/avatarbending/ability/air/AirForce.java src/main/java/com/avatarbending/ability/air/AirVfx.java src/main/java/com/avatarbending/primitive/VfxRamp.java src/main/java/com/avatarbending/entity/air/AirProjectileConstruct.java src/test/java/com/avatarbending/core/air/bending/PushMathTest.java src/test/java/com/avatarbending/core/air/bending/ConeSamplerTest.java src/test/java/com/avatarbending/ability/air/AirVfxTest.java
git commit -m "feat(air): push/deflect math, cone sampler, AirForce, air VfxSpecs and the AIR ramp

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---
## Task 5: `AirProjectileConstruct` - the one travelling air current

Modelled line-for-line on 1D's `FireProjectileConstruct` (swept segment, `ProjectileMath`, exact
range, part entities, owner and owner's-vehicle exclusion, effects sent before discard). One
construct serves every air projectile: packet, bullet, ball, crescent, blade and wake.

**Files:**
- Replace: `src/main/java/com/avatarbending/entity/air/AirProjectileConstruct.java` (Task 4 skeleton)
- Create: `src/main/java/com/avatarbending/registry/AirAbilityEntities.java`
- Create: `src/main/java/com/avatarbending/client/air/AirConstructRenderers.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (one line; ledger)
- Modify: `src/main/java/com/avatarbending/gametest/AbilityGameTestSupport.java` (containment; ledger)
- Modify: `en_us.json` (4B block: `entity.avatarbending.air_projectile`)
- Create: `src/main/java/com/avatarbending/gametest/air/AirAbilityTestSupport.java`
- Create: `src/main/java/com/avatarbending/gametest/air/AirProjectileGameTests.java`

**Interfaces:**
- Consumes: `BendingConstruct`, `ProjectileMath`, `AirWorldEdit`, `AirForce`, `AirVfx`, `AirDamage`, `AirLinks`.
- Produces: `AirProjectileConstruct.launch(owner, abilityId, origin, Params)`, `Params.builder(dir)`,
  `Shape`, `carry(Entity)`, `redirect(Vec3, ServerPlayer)`, `params()`;
  `AirAbilityEntities.AIR_PROJECTILE`, `ENTITY_TYPES`, `register(IEventBus)`;
  `AirAbilityTestSupport.freshAirState`, `caster`, `cast`, `tickChannels`, `constructsOf`.

- [ ] **Step 1: Write the failing GameTests and the air test support**

`src/main/java/com/avatarbending/gametest/air/AirAbilityTestSupport.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirTechnique;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Plan 4B GameTest helpers on top of 1D's AbilityGameTestSupport (real AbilityCaster.tryCast,
 * contained players). Detached players are never ticked by the level, so channel tests drive
 * AirChannels.tickPlayer themselves (plan deviation 16).
 */
public final class AirAbilityTestSupport {
    private AirAbilityTestSupport() {}

    /** An AIR bender at {@code tier} who has learned the given families; the first is equipped. */
    public static BenderState freshAirState(MasteryTier tier, String... families) {
        Abilities.bootstrap();
        BenderState state = new BenderState();
        state.forceElement(Element.AIR);
        state.setTier(MasteryTier.MASTER);
        for (String id : families) {
            var root = Abilities.REGISTRY.familyRoot(id).orElseThrow(() -> new IllegalArgumentException("not registered: " + id));
            if (state.learn(root.id(), root.element(), MasteryTier.NOVICE) != BenderState.LearnResult.LEARNED) {
                throw new IllegalStateException("setup: could not learn " + id);
            }
        }
        if (families.length > 0) state.equip(Abilities.REGISTRY.familyRoot(families[0]).orElseThrow().id());
        state.setTier(tier);
        return state;
    }

    /** A contained, detached caster standing at a relative block, facing yaw/pitch. */
    public static ServerPlayer caster(GameTestHelper helper, int x, int y, int z, float yaw, float pitch) {
        return AbilityGameTestSupport.spawnCaster(helper, x, y, z, yaw, pitch);
    }

    /** Casts through the real AbilityCaster with every spiritual-awareness roll fixed at 0.5 (deterministic). */
    public static boolean cast(ServerPlayer player, BenderState state, String id, float charge) {
        return AirTechnique.withFixedRoll(0.5f, () -> AbilityGameTestSupport.cast(player, state, id, charge));
    }

    /** Runs the per-tick channel logic {@code n} times, as PlayerTickEvent would. */
    public static void tickChannels(ServerPlayer player, BenderState state, int n) {
        for (int i = 0; i < n; i++) AirChannels.tickPlayer(player, state);
    }

    /** Constructs of {@code type} owned by {@code owner} inside this test's volume. */
    public static <T extends BendingConstruct> List<T> constructsOf(GameTestHelper helper, ServerPlayer owner, Class<T> type) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(40);
        return helper.getLevel().getEntitiesOfClass(type, box, c -> owner.getUUID().equals(c.ownerId()));
    }
}
```

`src/main/java/com/avatarbending/gametest/air/AirProjectileGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;

/** Plan 4B Task 5: the travelling air current, launched directly (no ability yet). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirProjectileGameTests {
    private static final ResourceLocation TEST_ID = new ResourceLocation(AvatarBending.MODID, "air_blast");

    private AirProjectileGameTests() {}

    private static AirProjectileConstruct.Params.Builder forward() {
        return AirProjectileConstruct.Params.builder(new Vec3(0, 0, 1));
    }

    @GameTest(template = "empty")
    public static void aPacketFliesThenKnocksBackOnALaterTick(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        double startZ = husk.getZ();
        AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition().add(0, -0.2, 0.5),
                forward().speed(1.0).range(12).knockback(1.2f, 0.2f).damage(1f).build());
        helper.assertTrue(constructsOf(helper, owner, AirProjectileConstruct.class).size() == 1, "one current in flight");
        helper.assertTrue(husk.getZ() == startZ, "not a laser: nothing moves in the tick of the cast");
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getZ() > startZ + 0.3, "the husk is blown back along +Z");
            helper.assertTrue(constructsOf(helper, owner, AirProjectileConstruct.class).isEmpty(), "a non-piercing packet is spent by the hit");
        });
    }

    @GameTest(template = "empty")
    public static void aPiercingCrescentHitsEveryoneInItsPathOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 7, 1, 1, 0f, 0f);
        LivingEntity a = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 1, 5));
        LivingEntity b = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 1, 8));
        float ha = a.getHealth(), hb = b.getHealth();
        AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition().add(0, -0.6, 0.5),
                forward().speed(1.2).range(11).size(1.5f, 0.6f).pierce(true).damage(2f).knockback(0.6f, 0.1f)
                        .shape(AirProjectileConstruct.Shape.CRESCENT).build());
        helper.succeedWhen(() -> {
            helper.assertTrue(a.getHealth() < ha && b.getHealth() < hb, "both husks across the crescent's width are struck");
            helper.assertTrue(a.getHealth() >= ha - 2.01f, "each target is struck once, not every tick");
        });
    }

    @GameTest(template = "empty")
    public static void aBladeCutsTimberWithinItsBudgetAndStopsAtMetal(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 3, 1, 1, 0f, 0f);
        helper.setBlock(new BlockPos(3, 2, 4), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(3, 2, 6), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(3, 2, 8), Blocks.IRON_BLOCK);
        AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition().add(0, -0.3, 0.4),
                forward().speed(1.5).range(11).size(0.3f, 0.1f).cuts(true).editBudget(2).damage(1f)
                        .shape(AirProjectileConstruct.Shape.BLADE).build());
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 4)).isAir(), "first log cut");
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 6)).isAir(), "second log cut (budget 2)");
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 8)).is(Blocks.IRON_BLOCK), "metal stops it");
            helper.assertTrue(constructsOf(helper, owner, AirProjectileConstruct.class).isEmpty(), "spent at the iron");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).isEmpty(), "no drops");
        });
    }

    @GameTest(template = "empty")
    public static void aGustPutsOutTheCampfireItStrikes(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 3, 1, 1, 0f, 40f);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.CAMPFIRE);
        AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition(),
                AirProjectileConstruct.Params.builder(owner.getLookAngle()).speed(0.8).range(8)
                        .gusts(true).editBudget(4).build());
        helper.succeedWhen(() -> helper.assertFalse(helper.getBlockState(new BlockPos(3, 1, 3))
                .getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "the campfire is blown out"));
    }

    @GameTest(template = "empty")
    public static void aCarriedItemRidesTheBall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 3, 1, 1, 0f, 0f);
        ItemEntity pie = new ItemEntity(helper.getLevel(), owner.getX(), owner.getEyeY(), owner.getZ() + 1,
                new ItemStack(Items.PUMPKIN_PIE));
        helper.getLevel().addFreshEntity(pie);
        AirProjectileConstruct ball = AirProjectileConstruct.launch(owner, TEST_ID, owner.getEyePosition().add(0, 0, 0.6),
                forward().speed(0.5).range(8).shape(AirProjectileConstruct.Shape.BALL).build());
        ball.carry(pie);
        double startZ = pie.getZ();
        helper.runAtTickTime(helper.getTick() + 6, () -> {
            helper.assertTrue(pie.getZ() > startZ + 1.5, "the item travels inside the ball");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aRedirectedCurrentChangesOwnerAndHeading(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer a = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer b = caster(helper, 3, 1, 10, 180f, 0f);
        AirProjectileConstruct c = AirProjectileConstruct.launch(a, TEST_ID, a.getEyePosition().add(0, 0, 0.5),
                forward().speed(0.4).range(12).build());
        c.redirect(new Vec3(0, 0, -1), b);
        helper.assertTrue(b.getUUID().equals(c.ownerId()), "the redirector owns it now");
        helper.assertTrue(c.params().direction().z < -0.99, "it heads back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anUnhitCurrentFliesExactlyItsRange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer owner = caster(helper, 3, 1, 1, 0f, -60f);
        Vec3 origin = owner.getEyePosition();
        AirProjectileConstruct c = AirProjectileConstruct.launch(owner, TEST_ID, origin,
                AirProjectileConstruct.Params.builder(new Vec3(0, 1, 0)).speed(0.7).range(5).build());
        double[] last = {origin.y};
        helper.onEachTick(() -> { if (c.isAlive()) last[0] = c.getY(); });
        helper.succeedWhen(() -> {
            helper.assertFalse(c.isAlive(), "it fizzles");
            helper.assertTrue(Math.abs(last[0] - (origin.y + 5)) < 0.05, "it flew exactly 5 blocks, ended at " + last[0]);
        });
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew compileJava --console=plain`
Expected: FAIL - `Params.builder`, `AirAbilityEntities`, `AirChannels.tickPlayer` (Task 6) missing.
`AirAbilityTestSupport.tickChannels` needs Task 6: until then make its body
`throw new UnsupportedOperationException("Task 6")` and restore the loop in Task 6 Step 6.

- [ ] **Step 2: `AirAbilityEntities`**

`src/main/java/com/avatarbending/registry/AirAbilityEntities.java`:

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.AirProjectileConstruct;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Plan 4B's construct types (ruling R4B-ENTITIES: Plan 4C owns registry/AirEntities). Own
 * DeferredRegister, one hook line in AvatarBending (R-MS / R-REGISTRIES). Each later 4B construct adds
 * one entry here and one line in client/air/AirConstructRenderers.
 */
public final class AirAbilityEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AvatarBending.MODID);

    /** {@code avatarbending:air_projectile}: every travelling air current. Tracked 4 chunks, updated every tick (fast mover). */
    public static final RegistryObject<EntityType<AirProjectileConstruct>> AIR_PROJECTILE =
            ENTITY_TYPES.register("air_projectile", () ->
                    EntityType.Builder.<AirProjectileConstruct>of(AirProjectileConstruct::new, MobCategory.MISC)
                            .sized(0.3f, 0.3f).fireImmune().clientTrackingRange(4).updateInterval(1)
                            .build("air_projectile"));

    private AirAbilityEntities() {}

    public static void register(IEventBus modBus) { ENTITY_TYPES.register(modBus); }
}
```

`AvatarBending` constructor, one line after `FireEntities.register(modBus);`:

```java
        com.avatarbending.registry.AirAbilityEntities.register(modBus); // Plan 4B (R4B-ENTITIES)
```

`src/main/java/com/avatarbending/client/air/AirConstructRenderers.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.AirAbilityEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Plan 4B: every air construct renders NOTHING - its look arrives through the VfxSpec seam (same
 * contract as client.ConstructRenderers, whose NoopRenderer is package-private). One line per type.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AirConstructRenderers {
    private AirConstructRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AirAbilityEntities.AIR_PROJECTILE.get(), NoopRenderer::new);
    }

    static final class NoopRenderer<T extends Entity> extends EntityRenderer<T> {
        private static final ResourceLocation BLANK = new ResourceLocation("minecraft", "textures/entity/creeper/creeper.png");

        NoopRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

        @Override public ResourceLocation getTextureLocation(T entity) { return BLANK; }

        @Override
        public void render(T entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffer, int light) {
            // Intentionally nothing: visuals arrive through the VfxSpec seam.
        }
    }
}
```

Lang (4B block): `"entity.avatarbending.air_projectile": "Air Current"`.

- [ ] **Step 3: Containment for every construct (R4B-CONTAIN)**

In `gametest/AbilityGameTestSupport.java`, `cullStrays`: replace

```java
        for (FireProjectileConstruct fireball
                : level.getEntities(EntityTypeTest.forClass(FireProjectileConstruct.class), e -> true)) {
            UUID owner = fireball.ownerId();
            double[] box = owner == null ? null : FOOTPRINTS.get(owner);
            if (box != null && isOutsideFootprint(fireball.getX(), fireball.getZ(), box)) {
                fireball.discard();
            }
        }
```

with

```java
        // Plan 4B (R4B-CONTAIN): every bending construct, not only fireballs, stays in its own test.
        for (BendingConstruct construct
                : level.getEntities(EntityTypeTest.forClass(BendingConstruct.class), e -> true)) {
            UUID owner = construct.ownerId();
            double[] box = owner == null ? null : FOOTPRINTS.get(owner);
            if (box != null && isOutsideFootprint(construct.getX(), construct.getZ(), box)) {
                construct.discard();
            }
        }
```

and the import `com.avatarbending.entity.fire.FireProjectileConstruct` -> `com.avatarbending.entity.BendingConstruct`
(keep the fire import if anything else in the file still uses it). Ledger it.

- [ ] **Step 4: Implement `AirProjectileConstruct`** (replace the skeleton)

`src/main/java/com/avatarbending/entity/air/AirProjectileConstruct.java`:

```java
package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirForce;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.core.air.bending.AirDamage;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.HitTracker;
import com.avatarbending.primitive.ProjectileMath;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Every travelling air current (Plan 4B, mirrors ruling R-PROJ's FireProjectileConstruct): Air
 * Blast's packets, the kick and the heavy pulse, Aircupressure's bullets, Air Ball, Air Swipe's
 * crescent, Air Blades, Concussive Wake. Configured once by {@link Params}, then flown server-side:
 * <ol>
 *   <li><b>Swept, no tunnelling</b> - a block clip and an entity sweep over the WHOLE step,
 *       {@link ProjectileMath#segmentBoxEntry}; candidate boxes are inflated by hit radius plus the
 *       current's half width/height, so a crescent or a body-shaped wake is wide. DEVIATION
 *       (approximation): the width is applied on both horizontal axes, not rotated to the heading.</li>
 *   <li><b>Living targets</b> - air damage ({@link AirDamage}, causing = the bender) and a push along
 *       the heading; a refused hit (PvP off, shield, claim) neither knocks back nor staggers (1D M1
 *       parity). Non-piercing currents are spent by the first; piercing ones strike each once.</li>
 *   <li><b>Loose things</b> - items, vanilla projectiles, falling blocks, the 4C airball are pushed
 *       (or, for a deflecting crescent, sent along the heading as the bender's).</li>
 *   <li><b>Blocks</b> - a cutting current removes {@code air_cuttable} blocks and flies on (budget);
 *       a shearing one shears leaves it meets; otherwise the block stops it: temple hook, then gust
 *       edits (extinguish / snow) at the hit, all through {@link AirWorldEdit}.</li>
 *   <li><b>Path effects</b> - shearing and gusting currents also act on non-colliding plants, fires
 *       and snow layers they pass through: VOLUMETRIC samples of the swept path (not a ray seed).</li>
 *   <li><b>Range</b> - exactly {@link Params#range()} (last step shortened), then a fizzle.</li>
 * </ol>
 * Visuals via the VfxSpec seam only; all effects are sent before {@code discard()}.
 */
public class AirProjectileConstruct extends BendingConstruct {

    public enum Shape { PACKET, BULLET, BALL, CRESCENT, BLADE, WAKE }

    public record Params(Vec3 direction, double speed, double range, float hitRadius, float halfWidth,
                         float halfHeight, float damage, float knockback, float lift, boolean pierce,
                         int editBudget, boolean cuts, boolean shears, boolean gusts, boolean deflects,
                         int offBalanceTicks, AirLinks.Hit hit, Shape shape, float power) {
        public static final double MAX_SPEED = 6.0;
        public static final double MAX_RANGE = 64.0;

        public Params {
            if (direction == null || !Double.isFinite(direction.x) || !Double.isFinite(direction.y)
                    || !Double.isFinite(direction.z) || direction.lengthSqr() < 1e-12) {
                throw new IllegalArgumentException("direction must be finite and non-zero: " + direction);
            }
            direction = direction.normalize();
            if (!(speed > 0 && speed <= MAX_SPEED)) throw new IllegalArgumentException("speed " + speed);
            if (!(range > 0 && range <= MAX_RANGE)) throw new IllegalArgumentException("range " + range);
            if (!(hitRadius >= 0 && hitRadius <= 4)) throw new IllegalArgumentException("hitRadius " + hitRadius);
            if (!(halfWidth >= 0 && halfWidth <= 4) || !(halfHeight >= 0 && halfHeight <= 4)) throw new IllegalArgumentException("size");
            if (!(damage >= 0 && Float.isFinite(damage))) throw new IllegalArgumentException("damage " + damage);
            if (!(knockback >= 0 && knockback <= 6) || !(Math.abs(lift) <= 3)) throw new IllegalArgumentException("push");
            if (editBudget < 0 || editBudget > 64) throw new IllegalArgumentException("editBudget " + editBudget);
            if (offBalanceTicks < 0 || offBalanceTicks > 200) throw new IllegalArgumentException("offBalanceTicks");
            if (hit == null || shape == null) throw new IllegalArgumentException("hit/shape");
            power = Float.isNaN(power) ? 0f : Math.max(0f, Math.min(1f, power));
        }

        public Params withDirection(Vec3 d) {
            return new Params(d, speed, range, hitRadius, halfWidth, halfHeight, damage, knockback, lift, pierce,
                    editBudget, cuts, shears, gusts, deflects, offBalanceTicks, hit, shape, power);
        }

        public static Builder builder(Vec3 direction) { return new Builder(direction); }

        /** Defaults: a small knockback packet - speed 1.5, range 16, radius 0.25, 0.2x0.2, no damage, GUST. */
        public static final class Builder {
            private final Vec3 direction;
            private double speed = 1.5, range = 16;
            private float hitRadius = 0.25f, halfWidth = 0.2f, halfHeight = 0.2f, damage = 0f, knockback = 0.6f, lift = 0.15f, power = 0f;
            private boolean pierce, cuts, shears, gusts, deflects;
            private int editBudget, offBalanceTicks;
            private AirLinks.Hit hit = AirLinks.Hit.GUST;
            private Shape shape = Shape.PACKET;

            private Builder(Vec3 direction) { this.direction = direction; }

            public Builder speed(double v) { speed = v; return this; }
            public Builder range(double v) { range = v; return this; }
            public Builder hitRadius(float v) { hitRadius = v; return this; }
            public Builder size(float halfW, float halfH) { halfWidth = halfW; halfHeight = halfH; return this; }
            public Builder damage(float v) { damage = v; return this; }
            public Builder knockback(float strength, float up) { knockback = strength; lift = up; return this; }
            public Builder pierce(boolean v) { pierce = v; return this; }
            public Builder editBudget(int v) { editBudget = v; return this; }
            public Builder cuts(boolean v) { cuts = v; return this; }
            public Builder shears(boolean v) { shears = v; return this; }
            public Builder gusts(boolean v) { gusts = v; return this; }
            public Builder deflects(boolean v) { deflects = v; return this; }
            public Builder offBalance(int ticks) { offBalanceTicks = ticks; return this; }
            public Builder hit(AirLinks.Hit v) { hit = v; return this; }
            public Builder shape(Shape v) { shape = v; return this; }
            public Builder power(float v) { power = v; return this; }

            public Params build() {
                return new Params(direction, speed, range, hitRadius, halfWidth, halfHeight, damage, knockback, lift,
                        pierce, editBudget, cuts, shears, gusts, deflects, offBalanceTicks, hit, shape, power);
            }
        }
    }

    @Nullable private Params params;
    private double remaining;
    @Nullable private VfxHandle flight;
    @Nullable private UUID carried;
    private final HitTracker pushed = new HitTracker();
    private BlockEditBudget edits = new BlockEditBudget(0);

    public AirProjectileConstruct(EntityType<? extends AirProjectileConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Launches a current from {@code origin} (the fist, foot or mouth); from the eye if a block lies
     * between the eye and the origin, so nothing is cast through a wall the bender is pressed against.
     */
    public static AirProjectileConstruct launch(ServerPlayer owner, ResourceLocation abilityId, Vec3 origin, Params params) {
        ServerLevel level = owner.serverLevel();
        Vec3 eye = owner.getEyePosition();
        BlockHitResult wall = level.clip(new ClipContext(eye, origin, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 start = wall.getType() == HitResult.Type.MISS ? origin : eye;
        int life = ProjectileMath.lifeTicksFor(params.range(), params.speed(), 5);
        return BendingConstruct.spawn(level, AirAbilityEntities.AIR_PROJECTILE.get(), owner, abilityId, start, life, e -> {
            e.params = params;
            e.remaining = params.range();
            e.edits = new BlockEditBudget(params.editBudget());
            Vec3 d = params.direction();
            e.setDeltaMovement(d.scale(params.speed()));
            e.setRot((float) (Mth.atan2(d.x, d.z) * (180.0 / Math.PI)),
                    (float) (Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (180.0 / Math.PI)));
        });
    }

    @Nullable public Params params() { return params; }

    /** Air Ball's levitation: {@code entity} rides inside this current until it ends. */
    public void carry(Entity entity) { this.carried = entity.getUUID(); }

    /** Sends this current a new way on behalf of {@code newOwner} (swipe, shield, returning wind). Range restarts. */
    public void redirect(Vec3 direction, @Nullable ServerPlayer newOwner) {
        if (params == null || direction.lengthSqr() < 1e-12) return;
        params = params.withDirection(direction);
        remaining = params.range();
        if (newOwner != null) {
            ResourceLocation id = abilityId() != null ? abilityId() : new ResourceLocation("avatarbending", "air_blast");
            configure(newOwner, id, lifeTicks());
        }
        setDeltaMovement(params.direction().scale(params.speed()));
    }

    @Override
    protected void constructTick() {
        if (params == null || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        if (ProjectileMath.isSpent(remaining)) {
            onExpire();
            discard();
            return;
        }
        if (flight == null) flight = vfx().startAnchored(AirVfx.flight(params.shape(), params.power(), params.halfWidth()));
        ServerPlayer owner = owner();

        Vec3 from = position();
        Vec3 step = params.direction().scale(params.speed());
        double scale = ProjectileMath.stepScale(remaining, step.length());
        if (scale < 1.0) step = step.scale(scale);
        Vec3 to = from.add(step);
        double length = step.length();

        if (owner != null && (params.shears() || params.gusts())) sweepPath(level, owner, from, to);

        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double blockT = block.getType() == HitResult.Type.MISS ? ProjectileMath.MISS
                : ProjectileMath.blockHitFraction(from.distanceTo(block.getLocation()), length);

        for (Touch t : sweepEntities(level, from, to)) {
            if (blockT >= 0 && t.t() > blockT) break; // behind the wall
            if (t.living() != null) {
                strike(level, owner, t.living(), t.struck());
                if (!params.pierce()) {
                    conclude(level, t.living().getBoundingBox().getCenter());
                    return;
                }
            } else {
                pushLoose(owner, t.struck());
            }
        }

        if (blockT >= 0) {
            if (owner != null && passThrough(level, owner, block)) {
                advance(from.add(step.scale(blockT)), length * blockT);
                return;
            }
            hitBlock(level, owner, block);
            return;
        }
        BlockPos toPos = BlockPos.containing(to);
        if (level.hasChunkAt(toPos) && !level.isOutsideBuildHeight(toPos)) {
            advance(to, length);
        } else {
            onExpire();
            discard();
        }
    }

    private record Touch(double t, Entity struck, @Nullable LivingEntity living) {}

    private List<Touch> sweepEntities(ServerLevel level, Vec3 from, Vec3 to) {
        double rx = params.hitRadius() + params.halfWidth();
        double ry = params.hitRadius() + params.halfHeight();
        AABB motion = new AABB(from, to).inflate(rx, ry, rx);
        List<Touch> out = new ArrayList<>();
        for (Entity candidate : level.getEntities(this, motion, this::canTouch)) {
            AABB box = candidate.getBoundingBox().inflate(rx, ry, rx);
            double t = ProjectileMath.segmentBoxEntry(from.x, from.y, from.z, to.x, to.y, to.z,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            if (t < 0) continue;
            Entity root = candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
            out.add(new Touch(t, candidate, root instanceof LivingEntity l ? l : null));
        }
        out.sort(Comparator.comparingDouble(Touch::t));
        return out;
    }

    /** Never the owner, the owner's vehicle family, another construct, the carried thing, the dead or spectators. */
    private boolean canTouch(Entity candidate) {
        Entity root = candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
        if (root instanceof BendingConstruct || !root.isAlive() || root.isSpectator() || isOwner(root)) return false;
        if (carried != null && carried.equals(root.getUUID())) return false;
        if (root instanceof LivingEntity) {
            if (!(candidate instanceof PartEntity<?>) && !candidate.isPickable()) return false;
            ServerPlayer owner = owner();
            return owner == null || (root != owner.getRootVehicle() && !owner.isPassengerOfSameVehicle(root));
        }
        return true; // items, projectiles, falling blocks, the 4C airball: pushed, never struck
    }

    private void strike(ServerLevel level, @Nullable ServerPlayer owner, LivingEntity target, Entity struck) {
        if (!pushed.tryHit(target.getUUID())) return;
        if (params.damage() > 0f && !damageOnce(target, struck, params.damage(), AirDamage.source(level, this, owner))) {
            return; // a refused hit neither knocks back nor staggers
        }
        AirForce.push(owner, target, AirForce.along(params.direction(), params.knockback(), params.lift()), params.hit());
        if (params.offBalanceTicks() > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, params.offBalanceTicks(), 1, false, false));
        }
    }

    private void pushLoose(@Nullable ServerPlayer owner, Entity e) {
        if (!pushed.tryHit(e.getUUID())) return;
        if (params.deflects() && e instanceof Projectile) {
            AirForce.redirectAlong(owner, e, params.direction());
            return;
        }
        AirForce.push(owner, e, AirForce.along(params.direction(), params.knockback() * 0.8, params.lift()), params.hit());
    }

    /** Cut (or shear) the block in the way and keep flying; a wide blade also cuts its neighbours. */
    private boolean passThrough(ServerLevel level, ServerPlayer owner, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        boolean opened = (params.cuts() && AirWorldEdit.cut(level, owner, pos, face, edits))
                || (params.shears() && AirWorldEdit.shear(level, owner, pos, face, edits));
        if (opened && params.cuts() && params.halfWidth() >= 1f) {
            Vec3 side = new Vec3(-params.direction().z, 0, params.direction().x);
            if (side.lengthSqr() > 1e-6) {
                side = side.normalize();
                int reach = Math.round(params.halfWidth());
                for (int k = 1; k <= reach; k++) {
                    // Whole-block offsets from the cut block's centre: volumetric, not a ray seed.
                    AirWorldEdit.cut(level, owner, BlockPos.containing(Vec3.atCenterOf(pos).add(side.scale(k))), face, edits);
                    AirWorldEdit.cut(level, owner, BlockPos.containing(Vec3.atCenterOf(pos).subtract(side.scale(k))), face, edits);
                }
            }
        }
        return opened;
    }

    private void hitBlock(ServerLevel level, @Nullable ServerPlayer owner, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        if (owner != null) {
            AirLinks.templeBlock(level, pos, owner, params.power(), params.hit(), params.direction());
            if (params.gusts()) {
                AirWorldEdit.extinguish(level, owner, pos, face, edits);              // a campfire / candle hit
                AirWorldEdit.extinguish(level, owner, pos.relative(face), face, edits); // fire on the face (hit-face seed)
                AirWorldEdit.scatterSnow(level, owner, pos.relative(face), face, edits);
            }
        }
        conclude(level, hit.getLocation());
    }

    /** Volumetric samples of the swept path (every half block, across the width and height). */
    private void sweepPath(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 to) {
        if (edits.exhausted()) return;
        Vec3 d = to.subtract(from);
        int samples = Math.max(1, (int) Math.ceil(d.length() / 0.5));
        Vec3 side = new Vec3(-params.direction().z, 0, params.direction().x);
        side = side.lengthSqr() < 1e-6 ? Vec3.ZERO : side.normalize();
        int across = (int) Math.floor(params.halfWidth());
        int up = (int) Math.floor(params.halfHeight());
        for (int i = 1; i <= samples && !edits.exhausted(); i++) {
            Vec3 p = from.add(d.scale(i / (double) samples));
            for (int k = -across; k <= across; k++) {
                for (int j = -up; j <= up; j++) {
                    BlockPos pos = BlockPos.containing(p.add(side.scale(k)).add(0, j, 0)); // path sample, not a ray seed
                    if (params.shears()) AirWorldEdit.shear(level, owner, pos, Direction.UP, edits);
                    if (params.gusts()) {
                        AirWorldEdit.extinguish(level, owner, pos, Direction.UP, edits);
                        AirWorldEdit.scatterSnow(level, owner, pos, Direction.UP, edits);
                    }
                }
            }
        }
    }

    private void advance(Vec3 to, double travelled) {
        setPos(to);
        remaining -= travelled;
        moveCarried();
    }

    @Nullable
    private Entity carriedEntity() {
        return carried != null && level() instanceof ServerLevel l ? l.getEntity(carried) : null;
    }

    private void moveCarried() {
        Entity e = carriedEntity();
        if (e == null) return;
        e.setPos(getX(), getY() - e.getBbHeight() * 0.5, getZ());
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        e.hurtMarked = true;
    }

    private void releaseCarried() {
        Entity e = carriedEntity();
        if (e != null && params != null) {
            e.setDeltaMovement(params.direction().scale(params.speed() * 0.4));
            e.hurtMarked = true;
        }
        carried = null;
    }

    /** Impact effects, stop the flight effect, release the carried thing, remove - effects first. */
    private void conclude(ServerLevel level, Vec3 at) {
        setPos(at);
        releaseCarried();
        if (flight != null) flight.stop();
        vfx().play(AirVfx.impact(at, params.power()));
        ResourceLocation id = abilityId();
        if (id != null) AirLinks.cueFor(level, at, AirLinks.familyOf(id.toString()), AirLinks.Phase.IMPACT);
        discard();
    }

    @Override
    protected void onExpire() {
        if (params == null) return;
        releaseCarried();
        if (flight != null) flight.stop();
        vfx().play(AirVfx.fizzle(position()));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (params == null) return;
        Vec3 d = params.direction();
        tag.putDouble("DirX", d.x); tag.putDouble("DirY", d.y); tag.putDouble("DirZ", d.z);
        tag.putDouble("Speed", params.speed()); tag.putDouble("Range", params.range()); tag.putDouble("Remaining", remaining);
        tag.putFloat("HitRadius", params.hitRadius()); tag.putFloat("HalfWidth", params.halfWidth()); tag.putFloat("HalfHeight", params.halfHeight());
        tag.putFloat("Damage", params.damage()); tag.putFloat("Knockback", params.knockback()); tag.putFloat("Lift", params.lift());
        tag.putBoolean("Pierce", params.pierce()); tag.putInt("EditBudget", params.editBudget());
        tag.putBoolean("Cuts", params.cuts()); tag.putBoolean("Shears", params.shears()); tag.putBoolean("Gusts", params.gusts());
        tag.putBoolean("Deflects", params.deflects()); tag.putInt("OffBalance", params.offBalanceTicks());
        tag.putString("Hit", params.hit().name()); tag.putString("Shape", params.shape().name()); tag.putFloat("Power", params.power());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        params = null;
        flight = null;
        carried = null;
        if (!tag.contains("Speed", 99)) return;
        try {
            params = new Params(new Vec3(tag.getDouble("DirX"), tag.getDouble("DirY"), tag.getDouble("DirZ")),
                    tag.getDouble("Speed"), tag.getDouble("Range"), tag.getFloat("HitRadius"), tag.getFloat("HalfWidth"),
                    tag.getFloat("HalfHeight"), tag.getFloat("Damage"), tag.getFloat("Knockback"), tag.getFloat("Lift"),
                    tag.getBoolean("Pierce"), tag.getInt("EditBudget"), tag.getBoolean("Cuts"), tag.getBoolean("Shears"),
                    tag.getBoolean("Gusts"), tag.getBoolean("Deflects"), tag.getInt("OffBalance"),
                    AirLinks.Hit.valueOf(tag.getString("Hit")), Shape.valueOf(tag.getString("Shape")), tag.getFloat("Power"));
        } catch (IllegalArgumentException e) {
            params = null; // corrupt save: discards itself on its first tick
            return;
        }
        double left = tag.getDouble("Remaining");
        remaining = left > 0 && left <= params.range() ? left : params.range();
        edits = new BlockEditBudget(params.editBudget()); // a reloaded current gets its whole (capped) budget back
    }
}
```

- [ ] **Step 5: Build** - `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`.
Expected: BUILD SUCCESSFUL (with `tickChannels` throwing until Task 6), `AirVfxTest` 3/3,
`ClientBoundaryTest` green.

- [ ] **Step 6: Sabotage lines for Task 27**:
`aPacketFliesThenKnocksBackOnALaterTick` <- in `strike`, delete the `AirForce.push(...)` line;
`aPiercingCrescentHitsEveryoneInItsPathOnce` <- in `sweepEntities`, use `params.hitRadius()` for `rx` (drop `+ params.halfWidth()`);
`aBladeCutsTimberWithinItsBudgetAndStopsAtMetal` <- in `passThrough`, replace `AirWorldEdit.cut(...)` with `false`;
`aGustPutsOutTheCampfireItStrikes` <- in `hitBlock`, delete the first `extinguish(... pos ...)` line;
`aCarriedItemRidesTheBall` <- in `advance`, delete `moveCarried();`;
`aRedirectedCurrentChangesOwnerAndHeading` <- in `redirect`, delete the `configure(...)` call;
`anUnhitCurrentFliesExactlyItsRange` <- in `constructTick`, delete `if (scale < 1.0) step = step.scale(scale);`.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/entity/air/AirProjectileConstruct.java src/main/java/com/avatarbending/registry/AirAbilityEntities.java src/main/java/com/avatarbending/client/air/AirConstructRenderers.java src/main/java/com/avatarbending/AvatarBending.java src/main/java/com/avatarbending/gametest/AbilityGameTestSupport.java src/main/resources/assets/avatarbending/lang/en_us.json src/main/java/com/avatarbending/gametest/air/AirAbilityTestSupport.java src/main/java/com/avatarbending/gametest/air/AirProjectileGameTests.java
git commit -m "feat(air): AirProjectileConstruct - one swept air current for packets, balls, crescents, blades and wakes

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Task 6: Channels - "hold to maintain" on a release-only engine

**Files:**
- Create (pure): `core/air/bending/ChannelRules.java`, `FloatGrants.java`, `LapCounter.java`,
  `WakePower.java`, `HoverMath.java`, `ProjectionMath.java`
- Replace: `ability/air/AirChannel.java`, `ability/air/AirChannels.java` (Task 2 skeletons)
- Create: `ability/air/AirMotion.java`
- Modify: `gametest/air/AirAbilityTestSupport.java` (restore `tickChannels`)
- Test: `src/test/java/com/avatarbending/core/air/bending/{ChannelRulesTest,FloatGrantsTest,LapCounterTest,HoverMathTest,ProjectionMathTest}.java`
- Create: `src/main/java/com/avatarbending/gametest/air/AirChannelGameTests.java`

**Interfaces:**
- Produces: `ChannelRules.EndReason`, `check(...)`; `FloatGrants.Reason`, `grant`, `revoke`, `has`, `any`, `clear`;
  `LapCounter.sample(x,z)`, `laps()`; `WakePower.of(laps)`, `FULL_LAPS`; `HoverMath.verticalSpeed(y, target)`;
  `ProjectionMath.leash(anchor, desired, max)`; `AirChannel` (`Slot`, `slot()`, `endsOnRepress()`,
  `start`, `tick`, `end`); `AirChannels.start, find, isRunning, stop, stopAll, tickPlayer, consumeLaps,
  RELEASE_GUARD_TICKS, LAP_FAMILY`; `AirMotion.gravity, clearGravity, speed, step, clearSpeedAndStep,
  velocity, grantFloat, revokeFloat, hasFloat, hasAnyFloat, forget, modifierAmount`.

- [ ] **Step 1: Write the failing pure tests**

`src/test/java/com/avatarbending/core/air/bending/ChannelRulesTest.java`:

```java
package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.bending.ChannelRules.EndReason.*;
import static org.junit.jupiter.api.Assertions.*;

class ChannelRulesTest {
    @Test
    void endReasonsInPriorityOrder() {
        assertEquals(DEAD, ChannelRules.check(false, 1, 10, 1f, 50f, true, true));
        assertEquals(REPRESSED, ChannelRules.check(true, 1, 10, 1f, 50f, true, true));
        assertEquals(SNEAK, ChannelRules.check(true, 1, 10, 1f, 50f, false, true));
        assertEquals(CHI_OUT, ChannelRules.check(true, 1, 10, 1f, 0.5f, false, false));
        assertEquals(EXPIRED, ChannelRules.check(true, 11, 10, 1f, 50f, false, false));
        assertEquals(NONE, ChannelRules.check(true, 10, 10, 1f, 50f, false, false), "the last allowed tick still runs");
    }

    @Test
    void aFreeChannelNeverRunsOutOfChi() {
        assertEquals(NONE, ChannelRules.check(true, 1, 10, 0f, 0f, false, false));
        assertEquals(CHI_OUT, ChannelRules.check(true, 1, 10, 1f, Float.NaN, false, false), "NaN chi cannot pay");
    }
}
```

`src/test/java/com/avatarbending/core/air/bending/FloatGrantsTest.java`:

```java
package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static com.avatarbending.core.air.bending.FloatGrants.Reason.*;
import static org.junit.jupiter.api.Assertions.*;

class FloatGrantsTest {
    @Test
    void theFirstReasonTurnsMayflyOnAndTheLastTurnsItOff() {
        FloatGrants g = new FloatGrants();
        UUID p = UUID.randomUUID();
        assertTrue(g.grant(p, SPOUT, false));
        assertFalse(g.grant(p, FLIGHT, true), "already on: nothing to do");
        assertFalse(g.revoke(p, SPOUT), "FLIGHT still holds it");
        assertTrue(g.revoke(p, FLIGHT), "last reason gone: turn it off");
        assertFalse(g.any(p));
    }

    @Test
    void neverTurnsOffAMayflyItDidNotTurnOn() {
        FloatGrants g = new FloatGrants();
        UUID creative = UUID.randomUUID();
        assertFalse(g.grant(creative, SPOUT, true), "creative already flies");
        assertFalse(g.revoke(creative, SPOUT), "4B never revokes a mayfly it did not grant (R4B-FLOAT)");
    }

    @Test
    void revokingAnUngrantedReasonIsANoOpAndClearDropsEverything() {
        FloatGrants g = new FloatGrants();
        UUID p = UUID.randomUUID();
        assertFalse(g.revoke(p, BOARD));
        g.grant(p, BOARD, false);
        g.grant(p, SCOOTER, false);
        assertTrue(g.clear(p), "clear turns off what 4B turned on");
        assertFalse(g.has(p, BOARD));
    }
}
```

`src/test/java/com/avatarbending/core/air/bending/LapCounterTest.java`:

```java
package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LapCounterTest {
    private static int walkCircle(LapCounter c, double turns, double radius, int stepsPerTurn, int sign) {
        int pulses = 0;
        int steps = (int) Math.round(turns * stepsPerTurn);
        for (int i = 0; i <= steps; i++) {
            double a = sign * 2 * Math.PI * i / stepsPerTurn;
            if (c.sample(radius * Math.cos(a), radius * Math.sin(a))) pulses++;
        }
        return pulses;
    }

    @Test
    void walkingAStraightLineIsNoLap() {
        LapCounter c = new LapCounter();
        for (int i = 0; i < 100; i++) c.sample(i * 0.3, 0);
        assertEquals(0, c.laps());
    }

    @Test
    void circlesCountAsLapsEitherWayRoundWithOnePulsePerLap() {
        LapCounter cw = new LapCounter();
        assertEquals(2, walkCircle(cw, 2.6, 3, 40, 1));
        assertEquals(2, cw.laps());
        LapCounter ccw = new LapCounter();
        walkCircle(ccw, 1.2, 3, 40, -1);
        assertEquals(1, ccw.laps(), "Baguazhang walks both directions");
    }

    @Test
    void standingStillAndJitterDoNotTurn() {
        LapCounter c = new LapCounter();
        for (int i = 0; i < 200; i++) c.sample(0.01 * Math.cos(i), 0.01 * Math.sin(i));
        assertEquals(0, c.laps(), "sub-step jitter is not walking");
    }

    @Test
    void wakePowerScalesWithLapsToThree() {
        assertEquals(0.15f, WakePower.of(0), 1e-6f);
        assertTrue(WakePower.of(1) < WakePower.of(2));
        assertEquals(1f, WakePower.of(WakePower.FULL_LAPS), 1e-6f);
        assertEquals(1f, WakePower.of(10), 1e-6f);
    }
}
```

`src/test/java/com/avatarbending/core/air/bending/HoverMathTest.java`:

```java
package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HoverMathTest {
    @Test
    void risesTowardTheTargetAndSettles() {
        assertEquals(HoverMath.MAX_RISE, HoverMath.verticalSpeed(60, 70), 1e-9, "far below: full climb");
        assertEquals(0.0, HoverMath.verticalSpeed(70, 70), 1e-9, "at height: hover");
        assertTrue(HoverMath.verticalSpeed(70.5, 70) < 0, "above: sink back");
        assertEquals(-HoverMath.MAX_SINK, HoverMath.verticalSpeed(90, 70), 1e-9);
        assertEquals(0.0, HoverMath.verticalSpeed(Double.NaN, 70), 1e-9);
    }
}
```

`src/test/java/com/avatarbending/core/air/bending/ProjectionMathTest.java`:

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProjectionMathTest {
    @Test
    void theSpiritCannotDriftBeyondItsLeash() {
        Vec anchor = new Vec(0, 64, 0);
        Vec inside = new Vec(10, 64, 0);
        assertEquals(inside, ProjectionMath.leash(anchor, inside, 48));
        Vec far = ProjectionMath.leash(anchor, new Vec(100, 64, 0), 48);
        assertEquals(48.0, far.minus(anchor).length(), 1e-9);
        assertEquals(anchor, ProjectionMath.leash(anchor, new Vec(Double.NaN, 0, 0), 48));
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.core.air.bending.*" --console=plain`
Expected: FAIL - compilation.

- [ ] **Step 2: The pure classes**

`core/air/bending/ChannelRules.java`:

```java
package com.avatarbending.core.air.bending;

/** Why a channel ends (ruling R4B-CHANNEL), in priority order. Pure. */
public final class ChannelRules {
    public enum EndReason { NONE, DEAD, REPRESSED, SNEAK, CHI_OUT, EXPIRED, FINISHED, REPLACED, LOGOUT, DIMENSION, NOT_AIR }

    private ChannelRules() {}

    /**
     * @param age        ticks the channel has run, counting this one (1 on its first tick)
     * @param maxTicks   the channel's length; it runs while {@code age <= maxTicks}
     * @param repressed  a new BEND press of the same family since the channel began
     * @param sneakEdge  a fresh sneak press on a movement channel ("dismount")
     */
    public static EndReason check(boolean alive, int age, int maxTicks, float drainPerTick, float chi,
                                  boolean repressed, boolean sneakEdge) {
        if (!alive) return EndReason.DEAD;
        if (repressed) return EndReason.REPRESSED;
        if (sneakEdge) return EndReason.SNEAK;
        if (drainPerTick > 0f && !(chi >= drainPerTick)) return EndReason.CHI_OUT;
        if (age > maxTicks) return EndReason.EXPIRED;
        return EndReason.NONE;
    }
}
```

`core/air/bending/FloatGrants.java`:

```java
package com.avatarbending.core.air.bending;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who asked for a player's {@code mayfly} (ruling R4B-FLOAT): vanilla kicks a survival player who
 * floats for 80 ticks unless mayfly or Levitation, so every air hover grants it per reason, and 4B
 * only ever turns off a mayfly that 4B turned on. Pure.
 */
public final class FloatGrants {
    public enum Reason { SPOUT, SCOOTER, BOARD, TORNADO_RIDE, FLIGHT }

    private final Map<UUID, EnumSet<Reason>> reasons = new HashMap<>();
    private final Set<UUID> turnedOnByUs = new HashSet<>();

    /** @return true when the caller must now set mayfly ON (first reason, and it was off). */
    public boolean grant(UUID player, Reason reason, boolean mayflyAlreadyOn) {
        EnumSet<Reason> set = reasons.computeIfAbsent(player, k -> EnumSet.noneOf(Reason.class));
        boolean first = set.isEmpty();
        set.add(reason);
        if (first && !mayflyAlreadyOn) {
            turnedOnByUs.add(player);
            return true;
        }
        return false;
    }

    /** @return true when the caller must now set mayfly OFF (the last reason went and 4B had turned it on). */
    public boolean revoke(UUID player, Reason reason) {
        EnumSet<Reason> set = reasons.get(player);
        if (set == null || !set.remove(reason)) return false;
        if (!set.isEmpty()) return false;
        reasons.remove(player);
        return turnedOnByUs.remove(player);
    }

    public boolean has(UUID player, Reason reason) {
        EnumSet<Reason> set = reasons.get(player);
        return set != null && set.contains(reason);
    }

    public boolean any(UUID player) { return reasons.containsKey(player); }

    /** Drops every reason. @return true when mayfly must be turned off. */
    public boolean clear(UUID player) {
        reasons.remove(player);
        return turnedOnByUs.remove(player);
    }
}
```

`core/air/bending/LapCounter.java`:

```java
package com.avatarbending.core.air.bending;

/**
 * Concussive Wake's Baguazhang laps (ruling R4B-LAPS): sums the turning of the walking direction
 * while the hold lasts; every full 360 degrees in either direction is a lap. Pure.
 */
public final class LapCounter {
    /** Below this many blocks per sample the bender is standing, not walking. CONSTANT. */
    public static final double MIN_STEP = 0.05;

    private double lastX = Double.NaN, lastZ = Double.NaN, lastHeading = Double.NaN;
    private double turned;
    private int reported;

    /** @return true when this sample completes a new lap (one pulse per lap - spec 9). */
    public boolean sample(double x, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(z)) return false;
        if (!Double.isNaN(lastX)) {
            double dx = x - lastX, dz = z - lastZ;
            if (Math.hypot(dx, dz) >= MIN_STEP) {
                double heading = Math.atan2(dz, dx);
                if (!Double.isNaN(lastHeading)) turned += wrap(heading - lastHeading);
                lastHeading = heading;
            }
        }
        lastX = x;
        lastZ = z;
        int laps = laps();
        if (laps > reported) {
            reported = laps;
            return true;
        }
        return false;
    }

    public int laps() { return (int) Math.floor(Math.abs(turned) / (2 * Math.PI) + 1e-9); }

    private static double wrap(double a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }
}
```

`core/air/bending/WakePower.java`:

```java
package com.avatarbending.core.air.bending;

/** Concussive Wake: "charge scales with laps" (spec 15). CONSTANT: 3 laps is full; 0 laps still makes a weak wake. Pure. */
public final class WakePower {
    public static final int FULL_LAPS = 3;
    public static final float STANDING = 0.15f;

    private WakePower() {}

    public static float of(int laps) {
        int l = Math.max(0, Math.min(FULL_LAPS, laps));
        return STANDING + (1f - STANDING) * l / FULL_LAPS;
    }
}
```

`core/air/bending/HoverMath.java`:

```java
package com.avatarbending.core.air.bending;

/** The spout's height controller: climb toward the target height, hover there, sink back if above. Pure. CONSTANTs. */
public final class HoverMath {
    public static final double MAX_RISE = 0.35;
    public static final double MAX_SINK = 0.25;
    public static final double GAIN = 0.2;

    private HoverMath() {}

    /** Vertical speed (blocks/tick) to set at {@code y} when hovering at {@code target}. */
    public static double verticalSpeed(double y, double target) {
        if (!Double.isFinite(y) || !Double.isFinite(target)) return 0.0;
        double v = (target - y) * GAIN;
        if (Math.abs(target - y) < 0.05) return 0.0;
        return Math.max(-MAX_SINK, Math.min(MAX_RISE, v));
    }
}
```

`core/air/bending/ProjectionMath.java`:

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;

/** The projected spirit stays within {@code max} blocks of the body (CONSTANT leash). Pure. */
public final class ProjectionMath {
    private ProjectionMath() {}

    public static Vec leash(Vec anchor, Vec desired, double max) {
        if (!anchor.isFinite()) return Vec.ZERO;
        if (!desired.isFinite() || !(max > 0)) return anchor;
        Vec off = desired.minus(anchor);
        double d = off.length();
        if (d <= max) return desired;
        return PushMath.add(anchor, off.scale(max / d));
    }
}
```

Run the Step 1 command. Expected: PASS (2 + 3 + 4 + 1 + 1).

- [ ] **Step 3: `AirChannel`** (replace the skeleton)

```java
package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.ChannelRules;
import net.minecraft.server.level.ServerPlayer;

/**
 * A "hold to maintain" air technique after its release (ruling R4B-CHANNEL). One channel per slot
 * per player; starting another in the same slot ends the first. Server side only. The runtime
 * ({@link AirChannels}) spends the per-tick drain, applies the end rules, and calls
 * {@link #end} exactly once.
 */
public interface AirChannel {
    enum Slot { MOVEMENT, GUARD, STREAM, ARMED, SPIRIT }

    Slot slot();

    /** False for channels a re-press must not end (Wind Run: the recast is the cannonball). */
    default boolean endsOnRepress() { return true; }

    default void start(ServerPlayer player) {}

    /** One server tick. @return false when the channel has finished on its own. */
    boolean tick(ServerPlayer player, int age);

    /** Exactly once, whatever the reason; undo every attribute, grant and effect here. */
    default void end(ServerPlayer player, ChannelRules.EndReason why) {}
}
```

- [ ] **Step 4: `AirMotion`**

```java
package com.avatarbending.ability.air;

import com.avatarbending.core.air.bending.FloatGrants;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

/**
 * Moving the bender's own body (Plan 4B). Everything here is TRANSIENT (attribute modifiers are never
 * saved; mayfly is reverted on end/logout) so a crash cannot leave a player floating.
 * <ul>
 *   <li>Hover/rise: {@code forge:entity_gravity} x factor (synced, read by LivingEntity.travel - verified).</li>
 *   <li>Speed / stride: movement-speed and {@code forge:step_height_addition} modifiers.</li>
 *   <li>Float exemption: {@link FloatGrants} (ruling R4B-FLOAT).</li>
 *   <li>Velocity: set and {@code hurtMarked} so the owning client applies it.</li>
 * </ul>
 */
public final class AirMotion {
    public static final UUID GRAVITY_ID = UUID.fromString("5b8f6a0e-3f0e-4a8e-9d4c-4b4241495201");
    public static final UUID SPEED_ID = UUID.fromString("5b8f6a0e-3f0e-4a8e-9d4c-4b4241495202");
    public static final UUID STEP_ID = UUID.fromString("5b8f6a0e-3f0e-4a8e-9d4c-4b4241495203");

    private static final FloatGrants GRANTS = new FloatGrants();

    private AirMotion() {}

    /** factor 1 = normal gravity, 0 = weightless, negative = rises. */
    public static void gravity(LivingEntity e, double factor) {
        set(e, ForgeMod.ENTITY_GRAVITY.get(), GRAVITY_ID, "Airbending lift", factor - 1.0,
                AttributeModifier.Operation.MULTIPLY_TOTAL, factor == 1.0);
    }

    public static void clearGravity(LivingEntity e) { gravity(e, 1.0); }

    /** +{@code bonus} x movement speed (MULTIPLY_TOTAL), e.g. 1.0 = double speed. */
    public static void speed(LivingEntity e, double bonus) {
        set(e, Attributes.MOVEMENT_SPEED, SPEED_ID, "Airbending speed", bonus, AttributeModifier.Operation.MULTIPLY_TOTAL, bonus == 0.0);
    }

    /** +{@code blocks} of step height ("smooth stride"). */
    public static void step(LivingEntity e, double blocks) {
        set(e, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_ID, "Airbending stride", blocks, AttributeModifier.Operation.ADDITION, blocks == 0.0);
    }

    public static void clearSpeedAndStep(LivingEntity e) {
        speed(e, 0.0);
        step(e, 0.0);
    }

    /** The modifier's amount for GameTests (0 when absent). */
    public static double modifierAmount(LivingEntity e, Attribute attribute, UUID id) {
        AttributeInstance a = e.getAttribute(attribute);
        AttributeModifier m = a == null ? null : a.getModifier(id);
        return m == null ? 0.0 : m.getAmount();
    }

    public static void velocity(Entity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hasImpulse = true;
        e.hurtMarked = true;
    }

    public static void grantFloat(ServerPlayer p, FloatGrants.Reason reason) {
        if (p.isCreative() || p.isSpectator()) return;
        if (GRANTS.grant(p.getUUID(), reason, p.getAbilities().mayfly)) {
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
        }
    }

    public static void revokeFloat(ServerPlayer p, FloatGrants.Reason reason) {
        if (GRANTS.revoke(p.getUUID(), reason)) turnOff(p);
    }

    public static boolean hasFloat(ServerPlayer p, FloatGrants.Reason reason) { return GRANTS.has(p.getUUID(), reason); }

    public static boolean hasAnyFloat(ServerPlayer p) { return GRANTS.any(p.getUUID()); }

    /** Logout / death / element change: every air motion effect off. */
    public static void forget(ServerPlayer p) {
        if (GRANTS.clear(p.getUUID())) turnOff(p);
        clearGravity(p);
        clearSpeedAndStep(p);
    }

    private static void turnOff(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        p.getAbilities().mayfly = false;
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
    }

    private static void set(LivingEntity e, Attribute attribute, UUID id, String name, double amount,
                            AttributeModifier.Operation op, boolean remove) {
        AttributeInstance a = e.getAttribute(attribute);
        if (a == null) return;
        a.removeModifier(id);
        if (!remove) a.addTransientModifier(new AttributeModifier(id, name, amount, op));
    }
}
```

- [ ] **Step 5: `AirChannels`** (replace the skeleton)

```java
package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.ChannelRules.EndReason;
import com.avatarbending.core.air.bending.LapCounter;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The server runtime of air channels (ruling R4B-CHANNEL), plus two observations of the hold that
 * the engine does not expose as hooks: the WINDUP cue when a new air charge is stamped, and
 * Concussive Wake's laps (R4B-LAPS). Server thread only. {@link #tickPlayer} is the whole per-tick
 * rule: the PlayerTickEvent listener and the GameTests both call it (plan deviation 16).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirChannels {
    /** After a re-press ends a channel, the family cannot recast this long - covers that press's release. */
    public static final int RELEASE_GUARD_TICKS = ChargeClock.MAX_CHARGE_TICKS + 20;
    public static final String LAP_FAMILY = "avatarbending:concussive_wake";

    private static final Map<UUID, EnumMap<AirChannel.Slot, Running>> RUNNING = new HashMap<>();
    private static final Map<UUID, Integer> LAST_STAMP = new HashMap<>();
    private static final Map<UUID, LapCounter> LAPS = new HashMap<>();

    private static final class Running {
        final AirChannel channel;
        final String familyId;
        final int startTick;
        final int maxTicks;
        final float drain;
        int age;
        boolean sneakReleased;

        Running(AirChannel channel, String familyId, int startTick, int maxTicks, float drain) {
            this.channel = channel;
            this.familyId = familyId;
            this.startTick = startTick;
            this.maxTicks = maxTicks;
            this.drain = drain;
        }
    }

    private AirChannels() {}

    public static void start(ServerPlayer player, BenderState state, String familyId, AirChannel channel,
                             int maxTicks, float drainPerTick) {
        stop(player, state, channel.slot(), EndReason.REPLACED);
        Running r = new Running(channel, familyId, player.server.getTickCount(), Math.max(1, maxTicks), Math.max(0f, drainPerTick));
        r.sneakReleased = !player.isShiftKeyDown();
        RUNNING.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(AirChannel.Slot.class)).put(channel.slot(), r);
        channel.start(player);
    }

    public static <T extends AirChannel> Optional<T> find(ServerPlayer player, Class<T> type) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        if (mine == null) return Optional.empty();
        for (Running r : mine.values()) if (type.isInstance(r.channel)) return Optional.of(type.cast(r.channel));
        return Optional.empty();
    }

    public static boolean isRunning(ServerPlayer player, AirChannel.Slot slot) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        return mine != null && mine.containsKey(slot);
    }

    public static boolean stop(ServerPlayer player, @Nullable BenderState state, AirChannel.Slot slot, EndReason why) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        Running r = mine == null ? null : mine.get(slot);
        if (r == null) return false;
        end(player, state, slot, r, why);
        return true;
    }

    public static void stopAll(ServerPlayer player, @Nullable BenderState state, EndReason why) {
        for (AirChannel.Slot slot : AirChannel.Slot.values()) stop(player, state, slot, why);
    }

    /** Laps walked during the concussive-wake hold being released now; resets the count. */
    public static int consumeLaps(ServerPlayer player) {
        LapCounter c = LAPS.remove(player.getUUID());
        return c == null ? 0 : c.laps();
    }

    /** The whole per-tick rule (listener and GameTests). */
    public static void tickPlayer(ServerPlayer player, BenderState state) {
        observeCharge(player, state);
        UUID id = player.getUUID();
        if (state.getElement() != Element.AIR) {
            if (RUNNING.containsKey(id) || AirMotion.hasAnyFloat(player)) {
                stopAll(player, state, EndReason.NOT_AIR);
                AirMotion.forget(player);
            }
            return;
        }
        AirFlight.tick(player);
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(id);
        if (mine == null) return;
        for (AirChannel.Slot slot : AirChannel.Slot.values()) {
            Running r = mine.get(slot);
            if (r == null) continue;
            r.age++;
            boolean sneaking = player.isShiftKeyDown();
            boolean sneakEdge = slot == AirChannel.Slot.MOVEMENT && r.sneakReleased && sneaking;
            if (!sneaking) r.sneakReleased = true;
            EndReason why = ChannelRules.check(player.isAlive(), r.age, r.maxTicks, r.drain, state.chi().get(),
                    r.channel.endsOnRepress() && repressed(state, r), sneakEdge);
            if (why == EndReason.NONE) {
                if (r.drain > 0f) state.chi().spend(r.drain);
                if (!r.channel.tick(player, r.age)) why = EndReason.FINISHED;
            }
            if (why != EndReason.NONE) end(player, state, slot, r, why);
        }
    }

    private static boolean repressed(BenderState state, Running r) {
        ChargeClock.Start s = state.chargeStart();
        return s != null && r.familyId.equals(s.abilityId()) && s.tick() - r.startTick > 0;
    }

    private static void end(ServerPlayer player, @Nullable BenderState state, AirChannel.Slot slot, Running r, EndReason why) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        if (mine != null && mine.get(slot) == r) mine.remove(slot);
        if (mine != null && mine.isEmpty()) RUNNING.remove(player.getUUID());
        try {
            r.channel.end(player, why);
        } finally {
            if (why == EndReason.REPRESSED && state != null) guardRelease(state, r.familyId);
            AnimationSync.broadcastPhase(player, r.familyId, AnimationPhase.RECOVER);
        }
    }

    /** The release of the press that ended the channel must not recast it (R4B-CHANNEL). */
    private static void guardRelease(BenderState state, String familyId) {
        guard(state, familyId);
        for (Ability a : Abilities.REGISTRY.all()) if (familyId.equals(a.family())) guard(state, a.id());
    }

    private static void guard(BenderState state, String id) {
        state.cooldowns().set(id, Math.max(state.cooldowns().remaining(id), RELEASE_GUARD_TICKS));
    }

    private static void observeCharge(ServerPlayer player, BenderState state) {
        ChargeClock.Start s = state.chargeStart();
        if (s == null) return;
        UUID id = player.getUUID();
        Integer last = LAST_STAMP.get(id);
        if (last == null || last.intValue() != s.tick()) {
            LAST_STAMP.put(id, s.tick());
            Optional<Ability> charging = Abilities.REGISTRY.get(s.abilityId());
            if (charging.isPresent() && charging.get().element() == Element.AIR) {
                AirLinks.cueFor(player.level(), player.position(), charging.get().family(), AirLinks.Phase.WINDUP);
            }
            if (LAP_FAMILY.equals(s.abilityId())) LAPS.put(id, new LapCounter());
        }
        if (LAP_FAMILY.equals(s.abilityId())) {
            LapCounter laps = LAPS.computeIfAbsent(id, k -> new LapCounter());
            if (laps.sample(player.getX(), player.getZ())) {
                AirLinks.cueFor(player.level(), player.position(), LAP_FAMILY, AirLinks.Phase.PULSE);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        BenderData.of(player).ifPresent(data -> {
            if (data.state().getElement().isBender() || RUNNING.containsKey(player.getUUID())) tickPlayer(player, data.state());
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            stopAll(p, stateOf(p), EndReason.LOGOUT);
            AirMotion.forget(p);
            LAST_STAMP.remove(p.getUUID());
            LAPS.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) stopAll(p, stateOf(p), EndReason.DEAD);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) stopAll(p, stateOf(p), EndReason.DIMENSION);
    }

    @Nullable
    private static BenderState stateOf(ServerPlayer p) {
        return BenderData.of(p).resolve().map(BenderData::state).orElse(null);
    }
}
```

`AirChannels.tickPlayer` calls `AirFlight.tick` (Task 26). Until then create
`ability/air/AirFlight.java` as `public final class AirFlight { private AirFlight() {} static void tick(ServerPlayer p) {} }`
(Task 26 replaces it).

- [ ] **Step 6: Restore `AirAbilityTestSupport.tickChannels`** (the loop shown in Task 5).

- [ ] **Step 7: The channel GameTests**

`src/main/java/com/avatarbending/gametest/air/AirChannelGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirMotion;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/** Plan 4B Task 6: channel lifecycle, release guard, sneak dismount, float grants, laps. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirChannelGameTests {
    private static final String FAMILY = "avatarbending:test_channel_family";

    private AirChannelGameTests() {}

    /** A probe channel: counts ticks and records its end reason. */
    static final class Probe implements AirChannel {
        final Slot slot;
        int ticks;
        final List<ChannelRules.EndReason> ends = new ArrayList<>();
        Probe(Slot slot) { this.slot = slot; }
        @Override public Slot slot() { return slot; }
        @Override public boolean tick(ServerPlayer player, int age) { ticks++; return true; }
        @Override public void end(ServerPlayer player, ChannelRules.EndReason why) { ends.add(why); }
    }

    @GameTest(template = "empty")
    public static void aChannelDrainsChiAndExpiresOnce(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT);
        float chi = s.chi().get();
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 5, 1f);
        tickChannels(p, s, 8);
        helper.assertTrue(probe.ticks == 5, "ran exactly its 5 ticks, ran " + probe.ticks);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.EXPIRED)), "ended once, EXPIRED: " + probe.ends);
        helper.assertTrue(Math.abs((chi - s.chi().get()) - 5f) < 1e-3f, "drained 1 chi per tick");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aRepressEndsTheChannelAndGuardsItsRelease(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT);
        Probe probe = new Probe(AirChannel.Slot.STREAM);
        AirChannels.start(p, s, FAMILY, probe, 100, 0f);
        tickChannels(p, s, 2);
        s.stampChargeStart(FAMILY, p.server.getTickCount() + 1); // a new BEND press of the same family
        tickChannels(p, s, 1);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.REPRESSED)), "re-press ends it: " + probe.ends);
        helper.assertTrue(s.cooldowns().remaining(FAMILY) >= AirChannels.RELEASE_GUARD_TICKS - 1,
                "the press's own release must not recast (R4B-CHANNEL)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFreshSneakDismountsAMovementChannelButNotTheSneakItWasCastWith(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 2, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT);
        p.setShiftKeyDown(true); // a SHIFT variant is cast with sneak held
        Probe probe = new Probe(AirChannel.Slot.MOVEMENT);
        AirChannels.start(p, s, FAMILY, probe, 100, 0f);
        tickChannels(p, s, 3);
        helper.assertTrue(probe.ends.isEmpty(), "the sneak held at the cast does not dismount");
        p.setShiftKeyDown(false);
        tickChannels(p, s, 1);
        p.setShiftKeyDown(true);
        tickChannels(p, s, 1);
        helper.assertTrue(probe.ends.equals(List.of(ChannelRules.EndReason.SNEAK)), "a fresh sneak dismounts: " + probe.ends);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void floatGrantsAreRefCountedAndNeverTouchCreative(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        AirMotion.grantFloat(p, FloatGrants.Reason.SPOUT);
        AirMotion.grantFloat(p, FloatGrants.Reason.FLIGHT);
        helper.assertTrue(p.getAbilities().mayfly, "granted");
        AirMotion.revokeFloat(p, FloatGrants.Reason.SPOUT);
        helper.assertTrue(p.getAbilities().mayfly, "FLIGHT still holds it");
        AirMotion.revokeFloat(p, FloatGrants.Reason.FLIGHT);
        helper.assertFalse(p.getAbilities().mayfly, "last reason gone");

        ServerPlayer creative = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        creative.setGameMode(GameType.CREATIVE);
        AirMotion.grantFloat(creative, FloatGrants.Reason.SPOUT);
        AirMotion.revokeFloat(creative, FloatGrants.Reason.SPOUT);
        helper.assertTrue(creative.getAbilities().mayfly, "a creative player's flight is never revoked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gravityIsATransientModifierThatClears(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 2, 0f, 0f);
        AirMotion.gravity(p, 0.0);
        helper.assertTrue(Math.abs(p.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get())) < 1e-9, "weightless");
        AirMotion.clearGravity(p);
        helper.assertTrue(Math.abs(p.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get()) - 0.08) < 1e-9, "back to vanilla 0.08");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void circlingDuringTheWakeHoldCountsLaps(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT);
        s.stampChargeStart(AirChannels.LAP_FAMILY, p.server.getTickCount());
        double cx = p.getX(), cz = p.getZ();
        for (int i = 0; i <= 100; i++) { // 2.5 circles of radius 3, 40 steps a lap
            double a = 2 * Math.PI * i / 40.0;
            p.moveTo(cx + 3 * Math.cos(a), p.getY(), cz + 3 * Math.sin(a));
            AirChannels.tickPlayer(p, s);
        }
        helper.assertTrue(AirChannels.consumeLaps(p) == 2, "two full laps walked");
        helper.assertTrue(AirChannels.consumeLaps(p) == 0, "consumed");
        helper.succeed();
    }
}
```

- [ ] **Step 8: Build** - `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`.
Expected: BUILD SUCCESSFUL; the 11 new JUnit tests pass; `ClientBoundaryTest` green.

- [ ] **Step 9: Prove the JUnit tests can fail**
(a) `ChannelRules.check`: move the `repressed` line below `sneakEdge` -> `endReasonsInPriorityOrder` FAILS.
(b) `FloatGrants.revoke`: return `true` instead of `turnedOnByUs.remove(player)` -> `neverTurnsOffAMayflyItDidNotTurnOn` FAILS.
(c) `LapCounter.sample`: drop the `Math.hypot(...) >= MIN_STEP` guard -> `standingStillAndJitterDoNotTurn` FAILS.
(d) `HoverMath.verticalSpeed`: drop the `Math.abs(target - y) < 0.05` line and use `v` unclamped -> `risesTowardTheTargetAndSettles` FAILS.
Restore each.

GameTest sabotage lines for Task 27:
`aChannelDrainsChiAndExpiresOnce` <- in `AirChannels.tickPlayer`, delete `if (r.drain > 0f) state.chi().spend(r.drain);`;
`aRepressEndsTheChannelAndGuardsItsRelease` <- in `end`, delete the `guardRelease` line;
`aFreshSneakDismountsAMovementChannelButNotTheSneakItWasCastWith` <- in `start`, set `r.sneakReleased = true;`;
`floatGrantsAreRefCountedAndNeverTouchCreative` <- in `AirMotion.turnOff`, delete the creative/spectator guard and in `grantFloat` pass `false` for `mayflyAlreadyOn`;
`gravityIsATransientModifierThatClears` <- in `AirMotion.gravity`, pass `remove = false` always;
`circlingDuringTheWakeHoldCountsLaps` <- in `observeCharge`, delete the `laps.sample(...)` block.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/bending/ChannelRules.java src/main/java/com/avatarbending/core/air/bending/FloatGrants.java src/main/java/com/avatarbending/core/air/bending/LapCounter.java src/main/java/com/avatarbending/core/air/bending/WakePower.java src/main/java/com/avatarbending/core/air/bending/HoverMath.java src/main/java/com/avatarbending/core/air/bending/ProjectionMath.java src/main/java/com/avatarbending/ability/air/AirChannel.java src/main/java/com/avatarbending/ability/air/AirChannels.java src/main/java/com/avatarbending/ability/air/AirMotion.java src/main/java/com/avatarbending/ability/air/AirFlight.java src/main/java/com/avatarbending/gametest/air/AirAbilityTestSupport.java src/main/java/com/avatarbending/gametest/air/AirChannelGameTests.java src/test/java/com/avatarbending/core/air/bending/ChannelRulesTest.java src/test/java/com/avatarbending/core/air/bending/FloatGrantsTest.java src/test/java/com/avatarbending/core/air/bending/LapCounterTest.java src/test/java/com/avatarbending/core/air/bending/HoverMathTest.java src/test/java/com/avatarbending/core/air/bending/ProjectionMathTest.java
git commit -m "feat(air): channels for hold-to-maintain techniques, float grants, laps, hover and leash math

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Task 7: R-CHIWIRE - air chi regen through `AirChiRegen`

**Files:**
- Create: `src/main/java/com/avatarbending/core/air/bending/AirChiRegen.java`
- Modify: `src/main/java/com/avatarbending/core/BenderCapability.java` (the one AIR branch; ledger)
- Create: `src/main/java/com/avatarbending/gametest/air/AirChiGameTests4B.java`

- [ ] **Step 1: Master first.** `git log --oneline HEAD..master`; if 1D's chi wiring (`7af6a44`
"wire FireChiSampler") is on master, `git merge master` now and build.

- [ ] **Step 2: Write the failing GameTest**

`src/main/java/com/avatarbending/gametest/air/AirChiGameTests4B.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.bending.AirChiRegen;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Plan 4B Task 7 (R-CHIWIRE): BenderCapability's chi tick routes airbenders through AirChiRegen. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirChiGameTests4B {
    private AirChiGameTests4B() {}

    @GameTest(template = "empty")
    public static void anAttachedAirbenderRegeneratesThroughTheAirBranch(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AbilityGameTestSupport.newDetachedServerPlayer(helper);
        BenderState s = BenderData.of(p).resolve().orElseThrow().state();
        s.forceElement(Element.AIR);
        s.chi().setAbsolute(10f);
        AirData.of(p).resolve().orElseThrow().state().setAttachment(100f); // worst band: 0.3..0.7
        p.tickCount = AirChiRegen.SAMPLE_EVERY;                            // a sampling tick
        BenderCapability.tickPlayer(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        float gained = s.chi().get() - 10f;
        float plain = 0.25f * AirChiRegen.SAMPLE_EVERY;                    // what the un-wired line would give (2.5)
        helper.assertTrue(gained > 0f, "air regen is never zero (spec 1)");
        helper.assertTrue(gained < plain - 0.1f,
                "attachment 100 must cut regen below the plain 0.25/tick x 10 (got " + gained + ")");
        helper.succeed();
    }
}
```

(The plain line regenerates every tick at 0.25; `AirChiRegen` samples every 10 ticks at 2.5 x the
multiplier. With attachment 100 the multiplier is at most `1.5 x 0.7 = 1.05` only in an impossible
GameTest climate (altitude + autumn + thunder); in the GameTest world it is <= `1.25 x 0.7`.)

Compile: expected FAIL (`AirChiRegen` missing).

- [ ] **Step 3: `AirChiRegen`**

```java
package com.avatarbending.core.air.bending;

import com.avatarbending.core.ChiPool;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Air's chi regeneration (ruling R-CHIWIRE / R4B-CHIWIRE): element conditions (4A AirChiSampler:
 * open sky, altitude, autumn, wind; enclosed / deep underground - never zero) x the spiritual
 * unreliability band (R-SPIRIT) x the clothing chi bonus (4A monk/nun robes). Sampled every
 * {@link #SAMPLE_EVERY} ticks like 1D's FireChiSampler, and paid in one lump. MC-aware adapter.
 */
public final class AirChiRegen {
    public static final float BASE_REGEN_PER_TICK = 0.25f;
    public static final int SAMPLE_EVERY = 10;

    private AirChiRegen() {}

    public static void tickRegen(ServerPlayer player, ChiPool chi) {
        if (player.tickCount % SAMPLE_EVERY != 0) return;
        chi.tick(BASE_REGEN_PER_TICK * SAMPLE_EVERY, multiplierFor(player, player.getRandom().nextFloat()));
    }

    public static float multiplierFor(Player player, float roll) {
        return AirCastGate.regenMultiplier(AirLinks.chiConditions(player), AirLinks.attachment(player), roll,
                AirLinks.clothingChiRegen(player));
    }
}
```

- [ ] **Step 4: Wire the line (R-CHIWIRE).** In `core/BenderCapability.tickPlayer`:

**Form A** - this branch as written (plain line 77). Replace

```java
            state.chi().tick(0.25f, 1.0f); // element multipliers arrive with Task 8's conditions
```
with
```java
            if (state.getElement() == Element.AIR) {
                // Plan 4B (R-CHIWIRE): air chi conditions x spiritual awareness x clothing.
                com.avatarbending.core.air.bending.AirChiRegen.tickRegen(player, state.chi());
            } else {
                state.chi().tick(0.25f, 1.0f); // element multipliers arrive with Task 8's conditions
            }
```

**Form B** - after merging 1D's Task 4 (`if (state.getElement() == Element.FIRE) { ...FireChiSampler... } else { state.chi().tick(0.25f, 1.0f); ... }`):
insert exactly one branch between the FIRE block and the final `else`:

```java
            } else if (state.getElement() == Element.AIR) {
                // Plan 4B (R-CHIWIRE): air chi conditions x spiritual awareness x clothing.
                com.avatarbending.core.air.bending.AirChiRegen.tickRegen(player, state.chi());
```

Ledger which form was applied: `4B shared-file touch: BenderCapability chi line, form A|B (R-CHIWIRE)`.
Note 4A's "open risk": air's CEILING 1.5 must stay below fire's noon peak - unchanged here.

- [ ] **Step 5: Build** - `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain` -> BUILD SUCCESSFUL.

- [ ] **Step 6: Sabotage for Task 27:** `anAttachedAirbenderRegeneratesThroughTheAirBranch` <- revert the
`BenderCapability` edit (back to the plain line) -> gained = 2.5 -> red.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/core/air/bending/AirChiRegen.java src/main/java/com/avatarbending/core/BenderCapability.java src/main/java/com/avatarbending/gametest/air/AirChiGameTests4B.java
git commit -m "feat(air): wire air chi conditions, spiritual awareness and clothing into chi regen (R-CHIWIRE)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Task 8: The 66 air clips from the pose reference

Ruling R-ANIM / R-ANIM-NOW: Plan 1C has landed, so every air technique animates now, following
`docs/superpowers/specs/2026-10-02-animation-pose-reference.md` section 4 exactly: AA-1 (Air Blast
release), AA-2 (Tornado), AA-3 / AA-13 (Air Shield), AA-4 (Air Blast windup), AA-5 (Air Swipe),
AA-6 (Directed Funnel), **AA-7 (Breath of Wind: both arms raised on the inhale - R4B-BREATH-ARMS,
overriding the spec's "zero arm motion")**, AA-8 / AA-9 (Air Spout, flight hover), AA-10 / AA-11
(Spiritual Projection), AA-12 + the 4.2 Baguazhang circle walk (Concussive Wake). Abilities with no
still (Air Ball, Air Pull, Wind Run, Air Bomb, Aircupressure, Air Scooter, Air Blades - pose ref 5.4
and 7) are keyed from the air spec's own animation column; Yangchen's suffocation has no canon pose
at all and is marked [I].

**Files:**
- Create: `build_scripts/air/gen_air_clips.py`
- Create (generated, committed): `src/main/resources/assets/avatarbending/player_animation/air_*.json` (66)
- Test: `src/test/java/com/avatarbending/ability/air/AirClipJsonTest.java`

- [ ] **Step 1: Verify the body-bone sign before keying anything.** Re-run:

```bash
cd /c/Users/alonl/avatar_wt/phase-4-air
"/c/Program Files/Java/jdk-17/bin/javap" -cp .gradle/patched-libs/player-animation-lib-forge-patched-1.0.2-rc1-1.20.jar -c -p dev.kosmx.playerAnim.mixin.PlayerRendererMixin | sed -n '/applyBodyTransforms/,/return/p' | grep -n 'Axis\|m_85837_'
grep -n 'f_252403_\|f_252436_\|f_252529_' build/createMcpToSrg/output.tsrg
```

Expected: translate, `f_252403_` (ZP) with Z, `f_252436_` (YP) with Y, `f_252529_` (XP) with X,
translate. With `setupRotations`' `YP(180 - yRot)` before it, local +Z points backward, so a positive
XP angle tips the top backward; the loader negates body X, so **JSON body X = +lean leans forward**
(`BODY_PITCH_SIGN = 1`). If the bytecode differs, flip `BODY_PITCH_SIGN` and ledger it.

- [ ] **Step 2: Write the failing test**

`src/test/java/com/avatarbending/ability/air/AirClipJsonTest.java`:

```java
package com.avatarbending.ability.air;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Every air clip named in AirClips exists, parses through playerAnimator's own loader, and loops iff listed. */
class AirClipJsonTest {
    private static final Path DIR = Path.of("src/main/resources/assets/avatarbending/player_animation");

    @Test
    void everyAirClipExistsParsesAndHasTheRightLoopFlag() throws IOException {
        for (String clip : AirClips.clipNames()) {
            String base = clip.substring("avatarbending:".length());
            String path = "/assets/avatarbending/player_animation/" + base + ".json";
            try (InputStream in = AirClipJsonTest.class.getResourceAsStream(path)) {
                assertNotNull(in, "missing " + path + " - run python build_scripts/air/gen_air_clips.py");
                List<KeyframeAnimation> parsed = AnimationSerializing.deserializeAnimation(in);
                assertEquals(1, parsed.size(), path);
                KeyframeAnimation a = parsed.get(0);
                assertTrue(a.endTick > 0, path + " has no length");
                assertEquals(AirClips.LOOPING.contains(base), a.isInfinite(), base + " loop flag");
            }
        }
    }

    @Test
    void noStrayAirClipFiles() throws IOException {
        try (Stream<Path> files = Files.list(DIR)) {
            for (Path f : files.filter(p -> p.getFileName().toString().startsWith("air_")).toList()) {
                String name = "avatarbending:" + f.getFileName().toString().replace(".json", "");
                assertTrue(AirClips.clipNames().contains(name), "unbound clip file " + f);
            }
        }
    }

    @Test
    void theBreathOfWindInhaleRaisesBothArms() throws IOException {
        // R4B-BREATH-ARMS (pose reference AA-7, section 6 item 5).
        JsonObject bones = bones("air_breath_windup");
        for (String arm : new String[] {"right_arm", "left_arm"}) {
            JsonArray last = lastVector(bones.getAsJsonObject(arm).getAsJsonObject("rotation"));
            assertTrue(last.get(0).getAsFloat() <= -140f, arm + " must be raised overhead on the inhale, pitch " + last.get(0));
        }
    }

    @Test
    void theProjectionLoopHasNoMotionAtAll() throws IOException {
        // Spec 16: "no motion at all - the body must read as genuinely vacated".
        JsonObject bones = bones("air_projection_loop");
        for (Map.Entry<String, com.google.gson.JsonElement> bone : bones.entrySet()) {
            for (Map.Entry<String, com.google.gson.JsonElement> chan : bone.getValue().getAsJsonObject().entrySet()) {
                JsonArray first = null;
                for (Map.Entry<String, com.google.gson.JsonElement> kf : chan.getValue().getAsJsonObject().entrySet()) {
                    JsonArray v = kf.getValue().getAsJsonObject().getAsJsonArray("vector");
                    if (first == null) first = v;
                    assertEquals(first, v, bone.getKey() + "." + chan.getKey() + " moves");
                }
            }
        }
    }

    private static JsonObject bones(String clip) throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(DIR.resolve(clip + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
        return root.getAsJsonObject("animations").getAsJsonObject(clip).getAsJsonObject("bones");
    }

    private static JsonArray lastVector(JsonObject keyframes) {
        JsonArray last = null;
        for (Map.Entry<String, com.google.gson.JsonElement> e : keyframes.entrySet()) last = e.getValue().getAsJsonObject().getAsJsonArray("vector");
        return last;
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.ability.air.AirClipJsonTest" --console=plain`
Expected: FAIL - `missing /assets/avatarbending/player_animation/air_bagua_windup.json`.

- [ ] **Step 3: The generator**

`build_scripts/air/gen_air_clips.py`:

```python
#!/usr/bin/env python3
"""Plan 4B Task 8: every air playerAnimator clip, from the 2026-10-02 animation pose reference.

Run from the worktree root:   python build_scripts/air/gen_air_clips.py
Writes src/main/resources/assets/avatarbending/player_animation/air_*.json (66 files).

Units and signs are FireFistsAnimation's (read its javadoc):
  arm/leg pitch  0 hanging; NEGATIVE = forward/up (-90 horizontal forward, -180 overhead); + = back
  arm/leg roll   right + / left - = outward (away from the centre line)
  arm yaw        + swings a forward-pointing arm toward the player's RIGHT (vanilla bow-pose sign)
  torso          mod torso yaw, + = right shoulder forward; JSON stores -torso; arm pivots follow shoulder_offset
  body pitch     whole-player lean, + = FORWARD (plan Task 8 Step 1, BODY_PITCH_SIGN)
  body yaw/roll  whole-player turn / sideways lean (degrees)
  h              whole-player vertical offset in pixels (1/16 block), - = lowered
The vanilla limbs are rigid (no elbow/knee): bends are approximated by spread + drop, as in Fire Fists.
The head is never keyed. Every clip keys every bone at every keyframe time.
Confidence tags in comments are the pose reference's: [S] read off a still, [S~] estimate, [R] posture, [I] inferred.
"""
import json
import math
import os

OUT = os.path.join('src', 'main', 'resources', 'assets', 'avatarbending', 'player_animation')
CHANNELS = ('ra_p', 'ra_y', 'ra_r', 'la_p', 'la_y', 'la_r', 'rl_p', 'rl_r', 'll_p', 'll_r',
            'torso', 'b_p', 'b_y', 'b_r', 'h')
BODY_PITCH_SIGN = 1
EASES = {'linear', 'easeOutQuad', 'easeInQuad', 'easeInOutQuad', 'step'}
LIN, OUTQ, INQ, IO, STEP = 'linear', 'easeOutQuad', 'easeInQuad', 'easeInOutQuad', 'step'


def P(**kw):
    bad = set(kw) - set(CHANNELS)
    if bad:
        raise ValueError(f'unknown channels {bad}')
    return {c: float(kw.get(c, 0.0)) for c in CHANNELS}


def mix(base, **kw):
    out = dict(base)
    for k, v in kw.items():
        if k not in CHANNELS:
            raise ValueError(k)
        out[k] = float(v)
    return out


def shoulder_offset(torso_deg):
    theta = math.radians(-torso_deg)
    return 5 - 5 * math.cos(theta), 5 * math.sin(theta)


# ---------------------------------------------------------------- pose vocabulary
NEUTRAL = P()
# [R] 4.2 Baguazhang guard: lead (left) arm forward at shoulder height, palm forward; rear hand near/under
# the lead elbow; torso turned toward the circle's centre; knees bent (rigid legs: spread + 1 px drop).
BAGUA = P(la_p=-85, la_r=-5, ra_p=-55, ra_y=-20, ra_r=10, torso=-30, rl_p=10, ll_p=-10, rl_r=6, ll_r=-6, h=-1)
BAGUA_B = mix(BAGUA, la_p=-80, ra_p=-52, h=-1.2)
# AA-4 [S] deep forward lunge, lead arm up and forward in front of the face, rear arm swept back, torso ~20 forward.
AA4 = P(la_p=-115, la_r=-10, ra_p=40, ra_r=12, ll_p=-30, rl_p=25, b_p=20, h=-1.5)
AA4_B = mix(AA4, la_p=-112, b_p=18)
# AA-1 [S] one leg, rear leg lifted behind, torso pitched forward (~60 in the still; 35 here so the standing
# foot stays down - h compensates the 0.7-block body pivot), one arm punched forward at shoulder height.
AA1 = P(ra_p=-90, la_p=30, la_r=-10, rl_p=70, b_p=35, torso=25, h=-2)
KICK = P(rl_p=-85, ll_p=5, la_p=-60, ra_p=-40, b_p=-8, h=-0.5)              # spec: front snap kick
PUSH_A = P(ra_p=-90, la_p=-90, ra_r=12, la_r=-12, rl_r=14, ll_r=-4, h=-1)  # spec: both palms out, walking sideways
PUSH_B = mix(PUSH_A, rl_r=4, ll_r=-14)
ORBIT = P(ra_p=-70, la_p=-70, ra_r=-25, la_r=25, h=-0.5)                    # spec: hands circling toward each other
ORBIT_T = mix(ORBIT, ra_p=-80, la_p=-60, ra_r=-15, la_r=15)                 # ...the orbit tightens
BALL_THROW = P(ra_p=-95, la_p=-50, la_r=10, torso=40, rl_p=15, ll_p=-15)    # spec: whole body turns, lead palm
CARRY = P(ra_p=-100, la_p=-100, ra_r=-10, la_r=10)
SWEEP_R = P(ra_p=-80, ra_y=30, la_p=-40, torso=20, h=-1)                    # AA-3/AA-13 + spec: forearm across the centreline
SWEEP_L = P(ra_p=-80, ra_y=-45, la_p=-40, torso=-20, rl_r=20, h=-1)         # ...the rear foot steps around
STANCE = P(ra_p=-90, la_p=-90, ra_r=8, la_r=-8, rl_r=18, ll_r=-18, h=-2)    # stunning stance: keep stance, return the blast
WRAP = P(ra_p=-70, la_p=-70, ra_r=-45, la_r=45, h=4)                        # cocoon: arms wrap inward, jumping
FLING = P(ra_p=-20, la_p=-20, ra_r=80, la_r=-80, h=4)                       # ...then fling open
AA5 = P(ra_p=-20, ra_r=60, la_p=-30, la_r=-30, ll_p=-35, rl_p=30, torso=-30, h=-3)  # AA-5 [S] low lunge, arm low-outside
AA5_B = mix(AA5, h=-3.3, ra_r=58)
SWIPE_HIGH = P(ra_p=-130, ra_y=-50, ra_r=10, la_p=-20, torso=45, ll_p=-15, rl_p=10, h=-0.5)  # spec: high-across, discus turn
CATCH = P(la_p=-90, la_r=-5, ra_p=-40, torso=-20, h=-1)
RETURN = P(ra_p=-90, ra_y=40, la_p=-30, torso=30, h=-1)
REACH = P(ra_p=-90, la_p=-40, torso=15)                                      # spec: arm extends open-palmed
HOOK = P(ra_p=-30, ra_r=35, la_p=-30, torso=-10, b_y=60)                    # ...hooking retraction as the body spins away
AUG = P(ra_p=-100, la_p=-40, torso=20)
SPREAD = P(ra_p=-60, la_p=-60, ra_r=60, la_r=-60)
GATHER = P(ra_p=-30, la_p=-30, ra_r=10, la_r=-10, b_y=45)
RUN_A = P(b_p=25, ra_p=45, la_p=35, ra_r=12, la_r=-12, rl_p=-35, ll_p=35, h=-1.5)  # spec: pitched forward, arms trailing back low
RUN_B = mix(RUN_A, ra_p=35, la_p=45, rl_p=35, ll_p=-35)
WALL_A = P(ra_p=-40, la_p=40, rl_p=-40, ll_p=40)                           # spec: arms cut down and back each stride
WALL_B = P(ra_p=40, la_p=-40, rl_p=40, ll_p=-40)
CROSSED = P(ra_p=-60, la_p=-60, ra_r=-40, la_r=40, h=-1)                   # spec: from a crossed chest
COMPRESS = mix(CROSSED, h=-2)
FLUNG = P(ra_p=15, la_p=15, ra_r=75, la_r=-75, rl_r=25, ll_r=-25, h=-4)    # ...flung outward and down, wide low stance one frame
LEAP = P(ra_p=-170, la_p=-170, ra_r=10, la_r=-10, h=6)
DRIVE = P(ra_p=10, la_p=10, ra_r=70, la_r=-70, rl_r=22, ll_r=-22, h=-4)
NAVEL = P(ra_p=-30, la_p=-30, ra_r=-35, la_r=35, h=-2)                     # explosion: everything drawn in to the navel
EXPAND = P(ra_p=-60, la_p=-60, ra_r=90, la_r=-90, rl_r=25, ll_r=-25)       # ...full-body expansion
# AA-7 [S] Aang inhales: BOTH ARMS RAISED, hands near the head, elbows wide, feet together.
# R4B-BREATH-ARMS: this overrides the air spec's "zero arm motion" (pose reference section 6 item 5).
INHALE = P(ra_p=-150, la_p=-150, ra_r=35, la_r=-35)
INHALE_B = mix(INHALE, ra_p=-153, la_p=-153)
EXHALE = P(ra_r=10, la_r=-10, b_p=12, h=-0.5)                               # spec: head drives forward (head unkeyed: body lean)
WHISTLE = P(ra_p=-140, ra_r=-30)
HEAD_BACK = P(b_p=-10, ra_p=-20, la_p=-20, ra_r=20, la_r=-20)              # twisting wind: head back...
SNAP = P(b_p=15, ra_p=-10, la_p=-10, ra_r=30, la_r=-30)                    # ...then a forward snap
AA6 = P(torso=45, ra_p=-90, la_p=20, la_r=-5, rl_p=10, ll_p=-15, h=-1)     # AA-6 [S] lead hand forward, other at the hip
AA6_B = mix(AA6, ra_r=20, la_r=-20)                                         # wrists counter-rotating
AA6_PUSH = mix(AA6, ra_p=-95)
AA6_AIM = mix(AA6, ra_y=-20)
ARMS_UP = P(ra_p=-170, la_p=-170, ra_r=10, la_r=-10)                       # returning wind: stop dead, arms up
TWIRL = P(ra_p=-75, ra_r=5)                                                 # aircupressure: only wrist + two fingers move
TWIRL_B = mix(TWIRL, ra_p=-80, ra_r=12)
FLICK = mix(TWIRL, ra_p=-95, ra_r=0)
PALM = P(la_p=-90, la_r=-5)
ABSORB = P(la_p=-50, la_r=-10)
KNEE = P(ra_p=-25, la_p=-25, ra_r=-15, la_r=15, rl_r=12, ll_r=-12, h=-3)   # scooter mount: hands circle at knee height
KNEE_B = mix(KNEE, ra_r=-5, la_r=5)
HOP = mix(KNEE, h=4)
RIDE = P(ra_p=-30, la_p=30, la_r=-20, torso=10)                             # adults ride standing, a hand trailing
RIDE_B = mix(RIDE, torso=-10)                                               # counter-rotating against the spin
WHEEL = P(ra_p=-70, la_p=-70, ra_r=-40, la_r=40, torso=8)                   # air wheel: arms crossed inside the sphere
WHEEL_B = mix(WHEEL, torso=-8)
SPIRAL_1 = P(ra_p=-60, ra_r=40, la_p=-30, la_r=-25)                         # AA-8 + spec: arms spiralling down past the hips,
SPIRAL_2 = P(ra_p=-30, ra_r=25, la_r=-10, b_y=120)                          # turning slowly on the column's axis
SPIRAL_3 = P(ra_r=10, la_p=-60, la_r=-40, b_y=240)
SPIRAL_4 = mix(SPIRAL_1, b_y=360)
BOARD = P(ll_p=-25, rl_p=25, ra_r=70, la_r=-70, ra_p=-10, la_p=-10, b_r=5, h=-1)  # spec: surfer's stance (Gyatso)
BOARD_B = mix(BOARD, b_r=-5)
PRESS = P(ra_p=-50, la_p=-50, ra_r=20, la_r=-20)
PRESSED = P(ra_p=-30, la_p=-30, ra_r=15, la_r=-15, h=-1)
CHAMBER = P(rl_p=-40, rl_r=40, ra_p=-60, la_p=-60, ra_r=20, la_r=-20, h=5)  # AA-2 [S~] airborne, kicking leg chambered
ROUNDHOUSE = P(rl_p=-10, rl_r=100, b_r=-15, ra_p=-30, la_p=-30, ra_r=40, la_r=-50, h=5)  # leg high to the side, leaning away
VORTEX = P(ra_p=-90, la_p=-90, ra_y=40, la_y=40, h=-1)
VORTEX_B = mix(VORTEX, ra_y=-40, la_y=-40)
SPIN_0 = P(ra_r=60, la_r=-60, ra_p=-20, la_p=-20)                           # spec: a tight standing spin (Wulong Forest)
HIGH_GUARD = P(ra_p=-150, ra_r=20, la_p=-40)                                # air blades: knife-hand from a high guard
HIGH_GUARD_B = mix(HIGH_GUARD, ra_p=-148)
CUT = P(ra_p=-40, ra_r=-10, la_p=-40)                                       # ...dropping on a diagonal, stopped hard
CUT_HIPS = mix(CUT, torso=20)                                               # ...the hips arriving a beat late
REAP_A = P(ra_p=-90, la_p=-90, ra_y=60, la_y=60, torso=40)                  # staff: two-handed reaping arc, shaft edge-on
REAP_B = P(ra_p=-90, la_p=-90, ra_y=-60, la_y=-60, torso=-30)
CIRCLE = P(torso=-60, ra_p=-70, ra_r=10, la_p=-55, la_r=-15, rl_p=-18, ll_p=18, h=-1.5)  # [R] 4.2 / AA-12 circle walk
CIRCLE_B = mix(CIRCLE, rl_p=18, ll_p=-18)
THRUST = P(ra_p=-90, la_p=-90, ll_p=-25, rl_p=20, b_p=8, h=-1.5)           # spec: full stop, double-palm thrust
THRUST_WIDE = mix(THRUST, ra_r=35, la_r=-35)
SEATED = P(rl_p=-90, ll_p=-90, rl_r=25, ll_r=-25, ra_p=-35, la_p=-35, ra_r=-15, la_r=15, h=-10)  # AA-10/AA-11 [S]
CUP = P(ra_p=-90, ra_r=15, la_p=-40, torso=10)                              # [I] Yangchen: no canon pose; a Bagua palm cupping
CUP_B = mix(CUP, ra_r=35)
HOVER = P(ra_r=40, la_r=-40, ra_p=-5, la_p=-5, rl_p=-8, ll_p=-8)          # AA-9 [S] Zaheer hovering: arms out and slightly down
HOVER_B = mix(HOVER, ra_r=43, la_r=-43)
HANG = P(b_p=75, ra_p=-170, la_p=-170, ra_r=12, la_r=-12, rl_r=4, ll_r=-4)  # spec 3: hanging from the lift spars, feet on the stabilisers
HANG_B = mix(HANG, b_p=73)

# ---------------------------------------------------------------- clips: name -> (length s, loop, [(t, pose, ease)])
CLIPS = {
    'air_bagua_windup': (0.4, False, [(0.0, NEUTRAL, OUTQ), (0.4, BAGUA, LIN)]),
    'air_bagua_loop': (1.0, True, [(0.0, BAGUA, IO), (0.5, BAGUA_B, IO), (1.0, BAGUA, LIN)]),
    'air_blast_windup': (0.3, False, [(0.0, NEUTRAL, OUTQ), (0.3, AA4, LIN)]),
    'air_blast_loop': (1.0, True, [(0.0, AA4, IO), (0.5, AA4_B, IO), (1.0, AA4, LIN)]),
    'air_blast_release': (0.6, False, [(0.0, AA4, OUTQ), (0.15, AA1, INQ), (0.3, AA1, IO), (0.6, NEUTRAL, LIN)]),
    'air_blast_kick_release': (0.5, False, [(0.0, AA4, OUTQ), (0.15, KICK, INQ), (0.25, KICK, IO), (0.5, NEUTRAL, LIN)]),
    'air_blast_push_release': (1.0, True, [(0.0, PUSH_A, IO), (0.5, PUSH_B, IO), (1.0, PUSH_A, LIN)]),
    'air_ball_windup': (0.4, False, [(0.0, NEUTRAL, OUTQ), (0.4, ORBIT, LIN)]),
    'air_ball_loop': (0.6, True, [(0.0, ORBIT, IO), (0.3, ORBIT_T, IO), (0.6, ORBIT, LIN)]),
    'air_ball_release': (0.5, False, [(0.0, ORBIT_T, OUTQ), (0.15, BALL_THROW, IO), (0.5, NEUTRAL, LIN)]),
    'air_ball_levitate_release': (0.6, False, [(0.0, ORBIT_T, OUTQ), (0.2, CARRY, LIN), (0.4, CARRY, IO), (0.6, NEUTRAL, LIN)]),
    'air_shield_release': (1.0, True, [(0.0, SWEEP_R, IO), (0.5, SWEEP_L, IO), (1.0, SWEEP_R, LIN)]),
    'air_shield_stance_release': (0.5, False, [(0.0, BAGUA, OUTQ), (0.2, STANCE, IO), (0.5, NEUTRAL, LIN)]),
    'air_shield_cocoon_release': (0.9, False, [(0.0, BAGUA, OUTQ), (0.15, WRAP, LIN), (0.35, mix(WRAP, b_y=180, h=5), LIN),
                                               (0.55, mix(FLING, b_y=360), STEP), (0.6, FLING, IO), (0.9, NEUTRAL, LIN)]),
    'air_swipe_windup': (0.35, False, [(0.0, NEUTRAL, OUTQ), (0.35, AA5, LIN)]),
    'air_swipe_loop': (1.0, True, [(0.0, AA5, IO), (0.5, AA5_B, IO), (1.0, AA5, LIN)]),
    'air_swipe_release': (0.6, False, [(0.0, AA5, OUTQ), (0.2, SWIPE_HIGH, OUTQ), (0.4, mix(SWIPE_HIGH, torso=60), IO), (0.6, NEUTRAL, LIN)]),
    'air_swipe_redirect_release': (0.6, False, [(0.0, AA5, OUTQ), (0.15, CATCH, IO), (0.35, RETURN, IO), (0.6, NEUTRAL, LIN)]),
    'air_pull_release': (0.6, False, [(0.0, BAGUA, OUTQ), (0.1, REACH, IO), (0.4, HOOK, IO), (0.6, NEUTRAL, LIN)]),
    'air_pull_augment_release': (0.4, False, [(0.0, BAGUA, OUTQ), (0.1, AUG, IO), (0.4, NEUTRAL, LIN)]),
    'air_pull_gather_release': (0.7, False, [(0.0, BAGUA, OUTQ), (0.15, SPREAD, IO), (0.45, GATHER, IO), (0.7, NEUTRAL, LIN)]),
    'air_wind_run_windup': (0.3, False, [(0.0, NEUTRAL, OUTQ), (0.3, RUN_A, LIN)]),
    'air_wind_run_loop': (0.5, True, [(0.0, RUN_A, IO), (0.25, RUN_B, IO), (0.5, RUN_A, LIN)]),
    'air_wind_run_wall_release': (0.5, True, [(0.0, WALL_A, IO), (0.25, WALL_B, IO), (0.5, WALL_A, LIN)]),
    'air_bomb_windup': (0.3, False, [(0.0, NEUTRAL, OUTQ), (0.3, CROSSED, LIN)]),
    'air_bomb_loop': (0.8, True, [(0.0, CROSSED, IO), (0.4, COMPRESS, IO), (0.8, CROSSED, LIN)]),
    'air_bomb_release': (0.5, False, [(0.0, CROSSED, OUTQ), (0.1, FLUNG, IO), (0.3, mix(FLUNG, h=0, rl_r=8, ll_r=-8), IO), (0.5, NEUTRAL, LIN)]),
    'air_bomb_shockwave_release': (0.8, False, [(0.0, CROSSED, OUTQ), (0.25, LEAP, INQ), (0.5, DRIVE, OUTQ), (0.8, NEUTRAL, LIN)]),
    'air_bomb_explosion_release': (0.7, False, [(0.0, CROSSED, OUTQ), (0.15, NAVEL, LIN), (0.3, NAVEL, INQ), (0.4, EXPAND, IO), (0.7, NEUTRAL, LIN)]),
    'air_breath_windup': (0.5, False, [(0.0, NEUTRAL, OUTQ), (0.5, INHALE, LIN)]),
    'air_breath_loop': (1.0, True, [(0.0, INHALE, IO), (0.5, INHALE_B, IO), (1.0, INHALE, LIN)]),
    'air_breath_release': (0.6, False, [(0.0, INHALE, OUTQ), (0.15, mix(EXHALE, ra_p=-60, la_p=-60), IO), (0.3, EXHALE, IO), (0.6, NEUTRAL, LIN)]),
    'air_breath_amplify_release': (0.5, False, [(0.0, INHALE, OUTQ), (0.15, WHISTLE, LIN), (0.35, WHISTLE, IO), (0.5, NEUTRAL, LIN)]),
    'air_breath_twisting_release': (0.6, False, [(0.0, INHALE, OUTQ), (0.15, HEAD_BACK, INQ), (0.25, SNAP, OUTQ), (0.6, NEUTRAL, LIN)]),
    'air_funnel_windup': (0.4, False, [(0.0, NEUTRAL, OUTQ), (0.4, AA6, LIN)]),
    'air_funnel_loop': (0.6, True, [(0.0, AA6, IO), (0.3, AA6_B, IO), (0.6, AA6, LIN)]),
    'air_funnel_release': (0.5, False, [(0.0, AA6, OUTQ), (0.15, AA6_PUSH, IO), (0.5, NEUTRAL, LIN)]),
    'air_funnel_aim_release': (0.4, False, [(0.0, AA6, OUTQ), (0.15, AA6_AIM, IO), (0.4, NEUTRAL, LIN)]),
    'air_funnel_returning_release': (1.0, False, [(0.0, AA6, OUTQ), (0.3, CIRCLE, IO), (0.6, CIRCLE_B, IO), (0.75, ARMS_UP, IO), (1.0, NEUTRAL, LIN)]),
    'air_acu_windup': (0.3, False, [(0.0, NEUTRAL, OUTQ), (0.3, TWIRL, LIN)]),
    'air_acu_loop': (0.3, True, [(0.0, TWIRL, IO), (0.15, TWIRL_B, IO), (0.3, TWIRL, LIN)]),
    'air_acu_release': (0.3, False, [(0.0, TWIRL, OUTQ), (0.05, FLICK, IO), (0.15, TWIRL, IO), (0.3, NEUTRAL, LIN)]),
    'air_acu_catch_release': (0.5, False, [(0.0, TWIRL, OUTQ), (0.1, PALM, LIN), (0.35, ABSORB, IO), (0.5, NEUTRAL, LIN)]),
    'air_scooter_windup': (0.5, False, [(0.0, NEUTRAL, OUTQ), (0.2, KNEE, IO), (0.35, KNEE_B, IO), (0.45, HOP, LIN), (0.5, HOP, LIN)]),
    'air_scooter_loop': (1.0, True, [(0.0, RIDE, IO), (0.5, RIDE_B, IO), (1.0, RIDE, LIN)]),
    'air_scooter_wheel_release': (1.0, True, [(0.0, WHEEL, IO), (0.5, WHEEL_B, IO), (1.0, WHEEL, LIN)]),
    'air_spout_windup': (0.4, False, [(0.0, NEUTRAL, OUTQ), (0.4, SPIRAL_1, LIN)]),
    'air_spout_loop': (1.2, True, [(0.0, SPIRAL_1, LIN), (0.4, SPIRAL_2, LIN), (0.8, SPIRAL_3, LIN), (1.2, SPIRAL_4, LIN)]),
    'air_spout_board_release': (1.0, True, [(0.0, BOARD, IO), (0.5, BOARD_B, IO), (1.0, BOARD, LIN)]),
    'air_spout_cloud_release': (0.6, False, [(0.0, SPIRAL_1, OUTQ), (0.2, PRESS, IO), (0.4, PRESSED, IO), (0.6, NEUTRAL, LIN)]),
    'air_tornado_windup': (0.4, False, [(0.0, NEUTRAL, OUTQ), (0.4, CHAMBER, LIN)]),
    'air_tornado_loop': (1.0, True, [(0.0, VORTEX, IO), (0.5, VORTEX_B, IO), (1.0, VORTEX, LIN)]),
    'air_tornado_release': (0.5, False, [(0.0, CHAMBER, OUTQ), (0.15, ROUNDHOUSE, IO), (0.3, mix(ROUNDHOUSE, h=2), IO), (0.5, NEUTRAL, LIN)]),
    'air_tornado_ride_release': (0.5, True, [(0.0, SPIN_0, LIN), (0.25, mix(SPIN_0, b_y=180), LIN), (0.5, mix(SPIN_0, b_y=360), LIN)]),
    'air_blades_windup': (0.3, False, [(0.0, NEUTRAL, OUTQ), (0.3, HIGH_GUARD, LIN)]),
    'air_blades_loop': (1.0, True, [(0.0, HIGH_GUARD, IO), (0.5, HIGH_GUARD_B, IO), (1.0, HIGH_GUARD, LIN)]),
    'air_blades_release': (0.4, False, [(0.0, HIGH_GUARD, OUTQ), (0.1, CUT, LIN), (0.15, CUT_HIPS, LIN), (0.25, CUT_HIPS, IO), (0.4, NEUTRAL, LIN)]),
    'air_blades_staff_release': (0.6, False, [(0.0, HIGH_GUARD, OUTQ), (0.1, REAP_A, IO), (0.35, REAP_B, IO), (0.6, NEUTRAL, LIN)]),
    'air_wake_circle_loop': (1.0, True, [(0.0, CIRCLE, IO), (0.5, CIRCLE_B, IO), (1.0, CIRCLE, LIN)]),
    'air_wake_release': (0.5, False, [(0.0, CIRCLE, OUTQ), (0.1, THRUST, LIN), (0.25, THRUST, IO), (0.5, NEUTRAL, LIN)]),
    'air_wake_wide_release': (0.5, False, [(0.0, CIRCLE, OUTQ), (0.1, THRUST_WIDE, LIN), (0.25, THRUST_WIDE, IO), (0.5, NEUTRAL, LIN)]),
    'air_projection_windup': (0.8, False, [(0.0, NEUTRAL, IO), (0.8, SEATED, LIN)]),
    'air_projection_loop': (1.0, True, [(0.0, SEATED, LIN), (1.0, SEATED, LIN)]),
    'air_suffocation_release': (1.0, True, [(0.0, CUP, IO), (0.5, CUP_B, IO), (1.0, CUP, LIN)]),
    'air_flight_hover': (1.0, True, [(0.0, HOVER, IO), (0.5, HOVER_B, IO), (1.0, HOVER, LIN)]),
    'air_glide_hang': (1.0, True, [(0.0, HANG, IO), (0.5, HANG_B, IO), (1.0, HANG, LIN)]),
}


def bone_vectors(p):
    dx, dz = shoulder_offset(p['torso'])
    return {
        'right_arm': {'rotation': [p['ra_p'], p['ra_y'], p['ra_r']], 'position': [dx, 0.0, dz]},
        'left_arm': {'rotation': [p['la_p'], p['la_y'], p['la_r']], 'position': [-dx, 0.0, -dz]},
        'right_leg': {'rotation': [p['rl_p'], 0.0, p['rl_r']]},
        'left_leg': {'rotation': [p['ll_p'], 0.0, p['ll_r']]},
        'torso': {'rotation': [0.0, -p['torso'], 0.0]},
        # loader: body X and Y are negated, so JSON = (sign*lean, -yaw, roll) renders (lean forward, yaw, roll)
        'body': {'rotation': [BODY_PITCH_SIGN * p['b_p'], -p['b_y'], p['b_r']], 'position': [0.0, p['h'], 0.0]},
    }


def same_pose(a, b):
    for c in CHANNELS:
        x, y = a[c], b[c]
        if c == 'b_y':
            x, y = x % 360.0, y % 360.0
        if abs(x - y) > 1e-6:
            return False
    return True


def check(name, length, loop, keys):
    ticks = length * 20
    assert abs(ticks - round(ticks)) < 1e-9, f'{name}: length {length} is not a whole tick'
    times = [k[0] for k in keys]
    assert times[0] == 0.0 and abs(times[-1] - length) < 1e-9, f'{name}: keys must run 0..length'
    assert all(b > a for a, b in zip(times, times[1:])), f'{name}: times must increase'
    for t, _, ease in keys:
        assert abs(t * 20 - round(t * 20)) < 1e-9, f'{name}: {t} is not a whole tick'
        assert ease in EASES, f'{name}: ease {ease}'
    if loop:
        assert same_pose(keys[0][1], keys[-1][1]), f'{name}: a loop must end where it starts'


def fmt(t):
    s = repr(round(t, 3))
    return s if '.' in s else s + '.0'


def build(name, length, loop, keys):
    check(name, length, loop, keys)
    bones = {}
    for t, pose, ease in keys:
        for bone, chans in bone_vectors(pose).items():
            for chan, vec in chans.items():
                kf = {'vector': [round(v, 6) + 0.0 for v in vec]}
                if ease != LIN:
                    kf['easing'] = ease
                bones.setdefault(bone, {}).setdefault(chan, {})[fmt(t)] = kf
    return {'format_version': '1.8.0',
            'animations': {name: {'animation_length': length, 'loop': loop, 'bones': bones}}}


def main():
    os.makedirs(OUT, exist_ok=True)
    assert len(CLIPS) == 66, f'expected 66 air clips, have {len(CLIPS)}'
    for name, (length, loop, keys) in CLIPS.items():
        with open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
            json.dump(build(name, length, loop, keys), f, indent=2)
            f.write('\n')
    print(f'wrote {len(CLIPS)} clips to {OUT}')


if __name__ == '__main__':
    main()
```

- [ ] **Step 4: Generate** - `cd /c/Users/alonl/avatar_wt/phase-4-air && python build_scripts/air/gen_air_clips.py`
Expected: `wrote 66 clips to src/main/resources/assets/avatarbending/player_animation`.

- [ ] **Step 5: Run the test** - same command as Step 2. Expected: PASS (4 tests).

- [ ] **Step 6: Prove it can fail**
(a) Delete `air_tornado_loop.json` -> `everyAirClipExistsParsesAndHasTheRightLoopFlag` FAILS; regenerate.
(b) In the generator change `INHALE` to `P(ra_p=0, la_p=0)` and regenerate -> `theBreathOfWindInhaleRaisesBothArms` FAILS; restore and regenerate.
(c) Change `'air_projection_loop'`'s second key to `mix(SEATED, ra_p=-30)` -> the generator's loop check refuses; then disable that one assert temporarily -> `theProjectionLoopHasNoMotionAtAll` FAILS; restore, regenerate.

- [ ] **Step 7: Commit**

```bash
git add build_scripts/air/gen_air_clips.py src/main/resources/assets/avatarbending/player_animation/air_*.json src/test/java/com/avatarbending/ability/air/AirClipJsonTest.java
git commit -m "feat(air): 66 playerAnimator clips generated from the pose reference (Breath of Wind raises both arms)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

- [ ] **Step 8: Foundation review checkpoint** - dispatch one `sonnet` reviewer over Tasks 1-8
(`git diff <Task 0 base>..HEAD`), with this plan, CONTROLLER_RULES and the ledger. Fix Critical/
Important findings before Task 9; ledger Minors.

---
## Ability tasks - the common shape (Tasks 9-26)

Every family task has the same steps; each task below gives the files, the code and the tests.

1. **Write the failing definition test** (JUnit) - `ability/air/<Family>DefinitionTest` calling the
   shared `AirFamilyAssert.assertFamily(root, modifierOrNull, shiftOrNull)` (created in Task 9).
2. **Run it red** - compile failure (the family class does not exist).
3. **Implement the family class** with every body - but do NOT add its line to
   `AirAbilities.bootstrap` yet. Run the test again: it must FAIL with "`<root>` is not registered
   through Abilities.bootstrap" (this is the fail-first proof that the test exercises the real
   shared bootstrap and hook).
4. **Append the family's one line** to `AirAbilities.bootstrap`, in spec order. Run: PASS.
5. **Write the GameTests** (`gametest/air/<Family>GameTests`); they run once in Task 27. Each
   GameTest class below is shown from its `@GameTestHolder` annotation down; its imports are those
   of `AirBlastGameTests` (Task 9) plus every type its body names (the listed extras are the
   non-obvious ones).
6. **Lang** - append the family's ids to the 4B block of `en_us.json`
   (`"ability.avatarbending.<path>": "<AirTuning name>"`), plus any entity name.
7. **Build** - `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain`
   -> BUILD SUCCESSFUL; `ClientBoundaryTest` green.
8. **Record the GameTest sabotage lines** listed in the task in the task report (Task 27 applies them).
9. **Commit** the listed paths with the given message and the trailer
   `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.

Every body ends with `c.castPuff(...)` (R4B-ANIM) and uses `c.range/radius/damage` for every range,
radius and damage (spec 3: the staff and fans focus every ability, 4A's `AirFocus`).

---

## Task 9: Air Blast (spec ability 1) - and the shared definition assert

**Files:**
- Create: `src/test/java/com/avatarbending/ability/air/AirFamilyAssert.java`
- Create: `src/test/java/com/avatarbending/ability/air/AirBlastDefinitionTest.java`
- Create: `src/main/java/com/avatarbending/ability/air/AirBlast.java`
- Modify: `AirAbilities.java` (+`AirBlast.register(registry, animations);`)
- Create: `src/main/java/com/avatarbending/gametest/air/AirBlastGameTests.java`
- Modify: `en_us.json` (4B block)

- [ ] **Step 1: The shared assert and the definition test**

`src/test/java/com/avatarbending/ability/air/AirFamilyAssert.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationPhase;

import static org.junit.jupiter.api.Assertions.*;

/** One family registered through the REAL shared Abilities.bootstrap, with its slots and own release clips. */
final class AirFamilyAssert {
    private AirFamilyAssert() {}

    static void assertFamily(String root, String modifier, String shift) {
        Abilities.bootstrap();
        Ability r = Abilities.REGISTRY.get(root).orElseThrow(
                () -> new AssertionError(root + " is not registered through Abilities.bootstrap"));
        assertEquals(Element.AIR, r.element());
        assertTrue(r instanceof AirTechnique, root + " must be an AirTechnique");
        assertEquals(AirTuning.of(root).tier(), r.requiredTier());
        assertEquals(modifier != null ? modifier : root, Abilities.REGISTRY.resolve(root, AbilityVariant.MODIFIER));
        assertEquals(shift != null ? shift : root, Abilities.REGISTRY.resolve(root, AbilityVariant.SHIFT));
        for (String id : new String[] {root, modifier, shift}) {
            if (id == null) continue;
            assertEquals(AirClips.of(id).release(), Abilities.ANIMATIONS.clipFor(id, AnimationPhase.RELEASE).orElseThrow(),
                    id + " plays its own release clip (R4B-ANIM)");
        }
    }
}
```

`src/test/java/com/avatarbending/ability/air/AirBlastDefinitionTest.java`:

```java
package com.avatarbending.ability.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirBlastDefinitionTest {
    @Test
    void airBlastIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(AirBlast.ID, AirBlast.KICK, AirBlast.PUSH);
    }

    @Test
    void theHeavyPulseNeedsARealHold() {
        assertTrue(AirBlast.HEAVY_AT > 0f && AirBlast.HEAVY_AT < 1f);
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.ability.air.AirBlastDefinitionTest" --console=plain` -> FAIL (compile).

- [ ] **Step 2: `AirBlast`**

`src/main/java/com/avatarbending/ability/air/AirBlast.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 1, Air Blast (Novice). Canon: <i>air blast</i> (from the hands, feet or mouth);
 * <i>air punch / air kick</i>; <i>thundering gust</i>. Korra's first airbending move.
 * <ul>
 *   <li>PRIMARY - tap: a rapid compressed packet off the fist; hold (charge >= {@link #HEAVY_AT}):
 *       one heavy pulse, the thundering gust (ruling R4B-HOLD).</li>
 *   <li>MODIFIER {@link #KICK} - air kick: the packet leaves the foot.</li>
 *   <li>SHIFT {@link #PUSH} - a sustained push that holds a target back. It is the one SUSTAINED air
 *       hit, the only thing the temple's horn-pipe doors answer (spec 5). A channel (R4B-CHANNEL).</li>
 * </ul>
 * World (R-WORLD): gusts put out fire and blow out candles/campfires where they strike.
 * Animation: windup AA-4 (deep lunge, lead hand up), release AA-1 (long line, punch) - pose ref 4.1.
 */
public final class AirBlast {
    public static final String ID = "avatarbending:air_blast";
    public static final String KICK = "avatarbending:air_blast_kick";
    public static final String PUSH = "avatarbending:air_blast_push";
    /** CONSTANT: from this charge the packet is the heavy pulse. */
    public static final float HEAVY_AT = 0.5f;
    /** CONSTANT: block edits per cast (R-WORLD caps). */
    static final int EDIT_BUDGET = 6;
    static final float PUSH_RANGE = 7f;
    static final float PUSH_HALF_ANGLE = 20f;
    /** CONSTANT: the push holds a target back at this speed, never accelerating it past it. */
    static final double HOLD_SPEED = 0.35;

    private AirBlast() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirBlast::packet);
        AirAbilities.add(registry, animations, KICK, AirBlast::kick);
        AirAbilities.add(registry, animations, PUSH, AirBlast::push);
    }

    static void packet(AirCast c) {
        float p = c.charge();
        boolean heavy = p >= HEAVY_AT;
        AirProjectileConstruct.launch(c.player(), c.abilityId(), c.hand(),
                AirProjectileConstruct.Params.builder(c.look())
                        .speed(heavy ? 1.1 : 2.0).range(c.range(heavy ? 14f : 18f))
                        .hitRadius(heavy ? 0.5f : 0.25f).size(heavy ? 0.6f : 0.2f, heavy ? 0.6f : 0.2f)
                        .damage(c.damage(heavy ? 3f + 2f * p : 1.5f))
                        .knockback(heavy ? 1.4f + p : 0.7f, heavy ? 0.35f : 0.15f)
                        .gusts(true).editBudget(EDIT_BUDGET).hit(AirLinks.Hit.GUST)
                        .shape(heavy ? AirProjectileConstruct.Shape.BALL : AirProjectileConstruct.Shape.PACKET)
                        .power(p).build());
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }

    static void kick(AirCast c) {
        float p = c.charge();
        AirProjectileConstruct.launch(c.player(), c.abilityId(), c.foot(),
                AirProjectileConstruct.Params.builder(c.look())
                        .speed(1.8).range(c.range(14f)).hitRadius(0.3f).size(0.3f, 0.3f)
                        .damage(c.damage(2f + p)).knockback(1.0f + 0.5f * p, 0.3f)
                        .gusts(true).editBudget(EDIT_BUDGET).hit(AirLinks.Hit.GUST).power(p).build());
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.foot(), c.look());
    }

    static void push(AirCast c) {
        float range = c.range(PUSH_RANGE);
        VfxHandle vfx = c.ctx().vfx().startAnchored(AirVfx.stream(c.look(), range, PUSH_HALF_ANGLE));
        c.startChannel(new PushChannel(0.5f + 0.5f * c.charge(), range, vfx), 40 + Math.round(60f * c.charge()));
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }

    /** The held push (shift): every tick, everything in the cone is held back; every 10 ticks the block ahead gets a SUSTAINED hit. */
    static final class PushChannel implements AirChannel {
        private final float power;
        private final float range;
        private final VfxHandle vfx;
        private final BlockEditBudget edits = new BlockEditBudget(EDIT_BUDGET);

        PushChannel(float power, float range, VfxHandle vfx) {
            this.power = power;
            this.range = range;
            this.vfx = vfx;
        }

        @Override public Slot slot() { return Slot.STREAM; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            Vec3 look = p.getLookAngle();
            for (LivingEntity e : Targeting.cone(p, range, PUSH_HALF_ANGLE)) {
                double along = e.getDeltaMovement().dot(look);
                if (along < HOLD_SPEED) {
                    AirForce.push(p, e, AirForce.along(look, Math.min(0.18, HOLD_SPEED - along), 0.02), AirLinks.Hit.SUSTAINED);
                }
            }
            for (Entity e : AirForce.looseInCone(p, range, PUSH_HALF_ANGLE)) {
                AirForce.push(p, e, AirForce.along(look, 0.15, 0.02), AirLinks.Hit.SUSTAINED);
            }
            if (age % 10 == 0) {
                BlockHitResult hit = Targeting.raycastBlock(p, range + 1);
                if (hit.getType() == HitResult.Type.BLOCK) {
                    AirLinks.templeBlock(p.serverLevel(), hit.getBlockPos(), p, power, AirLinks.Hit.SUSTAINED, look);
                    AirWorldEdit.extinguish(p.serverLevel(), p, hit.getBlockPos(), hit.getDirection(), edits);
                    AirWorldEdit.extinguish(p.serverLevel(), p, hit.getBlockPos().relative(hit.getDirection()), hit.getDirection(), edits);
                }
            }
            if (age % 5 == 0) vfx.update(AirVfx.stream(look, range, PUSH_HALF_ANGLE)); // re-aim; also renews the lease
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) { vfx.stop(); }
    }
}
```

- [ ] **Step 3: Run red, then hook, then green.** Run the Step 1 command -> FAIL "air_blast is not
registered through Abilities.bootstrap". Append to `AirAbilities.bootstrap`:

```java
        AirBlast.register(registry, animations);
```

Run again -> PASS (2 tests).

- [ ] **Step 4: GameTests**

`src/main/java/com/avatarbending/gametest/air/AirBlastGameTests.java`:

```java
package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirBlast;
import com.avatarbending.ability.air.AirTechnique;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.*;

/** Plan 4B Task 9: Air Blast through the real AbilityCaster, and the R-SPIRIT cast gate. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirBlastGameTests {
    private AirBlastGameTests() {}

    @GameTest(template = "empty")
    public static void airBlastLaunchesAPacketThatKnocksBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        double z0 = husk.getZ();
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.ID, 0f), "a tap with full chi is accepted");
        helper.assertTrue(constructsOf(helper, p, AirProjectileConstruct.class).size() == 1, "one packet in flight");
        helper.succeedWhen(() -> helper.assertTrue(husk.getZ() > z0 + 0.3, "the husk is blown back"));
    }

    @GameTest(template = "empty")
    public static void aHeldBlastIsTheHeavierPulse(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer tap = caster(helper, 2, 1, 1, 0f, 0f);
        ServerPlayer held = caster(helper, 10, 1, 1, 0f, 0f);
        cast(tap, freshAirState(MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 0f);
        cast(held, freshAirState(MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 1f);
        var a = constructsOf(helper, tap, AirProjectileConstruct.class).get(0).params();
        var b = constructsOf(helper, held, AirProjectileConstruct.class).get(0).params();
        helper.assertTrue(b.shape() == AirProjectileConstruct.Shape.BALL && a.shape() == AirProjectileConstruct.Shape.PACKET, "hold = thundering gust");
        helper.assertTrue(b.damage() > a.damage() && b.knockback() > a.knockback() && b.speed() < a.speed(), "heavier and slower");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theKickLeavesFromTheFoot(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.KICK, 0f), "the kick is the modifier variant");
        AirProjectileConstruct c = constructsOf(helper, p, AirProjectileConstruct.class).get(0);
        helper.assertTrue(c.getY() < p.getEyeY() - 0.6, "launched at knee height, not from the fist");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anAttachedBendersChargedBlastCanMisfireWithChiSpent(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        AirLinks.addAttachment(p, 100f);
        float chi = s.chi().get();
        boolean cast = AirTechnique.withFixedRoll(0f, () -> AbilityGameTestSupport.cast(p, s, AirBlast.ID, 1f));
        helper.assertTrue(cast, "the cast itself is accepted - R-SPIRIT is never a hard block");
        helper.assertTrue(constructsOf(helper, p, AirProjectileConstruct.class).isEmpty(), "but it misfires: no packet");
        helper.assertTrue(s.chi().get() < chi, "chi stays spent (weakened and unreliable)");
        helper.assertTrue(s.cooldowns().remaining(AirBlast.ID) >= Math.round(8 * 1.2f), "and the cooldown is stretched");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCalmBenderNeverMisfiresAndKeepsTheBaseCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        AirTechnique.withFixedRoll(0f, () -> AbilityGameTestSupport.cast(p, s, AirBlast.ID, 1f));
        helper.assertTrue(constructsOf(helper, p, AirProjectileConstruct.class).size() == 1, "no attachment, no misfire");
        helper.assertTrue(s.cooldowns().remaining(AirBlast.ID) == 8, "base cooldown, was " + s.cooldowns().remaining(AirBlast.ID));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theSustainedPushHoldsAHuskBackAndDrainsChi(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 4));
        double z0 = husk.getZ();
        BenderState s = freshAirState(MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.PUSH, 0f), "shift variant");
        float chiAfterCast = s.chi().get();
        helper.onEachTick(() -> tickChannels(p, s, 1));
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getZ() > z0 + 1.0, "held back and driven away");
            helper.assertTrue(s.chi().get() < chiAfterCast, "the channel drains chi per tick");
        });
    }
}
```

- [ ] **Step 5: Lang** (4B block):

```json
  "ability.avatarbending.air_blast": "Air Blast",
  "ability.avatarbending.air_blast_kick": "Air Blast: Air Kick",
  "ability.avatarbending.air_blast_push": "Air Blast: Sustained Push"
```

- [ ] **Step 6: Build**, then record the sabotage lines:
`airBlastLaunchesAPacketThatKnocksBack` <- in `packet`, delete the `AirProjectileConstruct.launch(...)` statement;
`aHeldBlastIsTheHeavierPulse` <- set `HEAVY_AT = 2f`;
`theKickLeavesFromTheFoot` <- in `kick`, launch from `c.hand()`;
`anAttachedBendersChargedBlastCanMisfireWithChiSpent` <- in `AirTechnique.execute`, delete the misfire `if` block;
`aCalmBenderNeverMisfiresAndKeepsTheBaseCooldown` <- in `AirTechnique.execute`, set the cooldown to `cooldownTicks() * 2`;
`theSustainedPushHoldsAHuskBackAndDrainsChi` <- in `PushChannel.tick`, delete the living-entity loop.

- [ ] **Step 7: Commit**

```bash
git add src/test/java/com/avatarbending/ability/air/AirFamilyAssert.java src/test/java/com/avatarbending/ability/air/AirBlastDefinitionTest.java src/main/java/com/avatarbending/ability/air/AirBlast.java src/main/java/com/avatarbending/ability/air/AirAbilities.java src/main/java/com/avatarbending/gametest/air/AirBlastGameTests.java src/main/resources/assets/avatarbending/lang/en_us.json
git commit -m "feat(air): Air Blast - packet, heavy pulse, air kick, sustained push

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Task 10: Air Ball (spec ability 2)

**Files:** `ability/air/AirBall.java`; `test/.../AirBallDefinitionTest.java`; `AirAbilities` (+1 line);
`gametest/air/AirBallGameTests.java`; `en_us.json`.

- [ ] **Step 1: Definition test** - `AirFamilyAssert.assertFamily(AirBall.ID, AirBall.LEVITATE, null)`
plus `assertTrue(AirBall.isSmall(0.6f, 0.7f) && !AirBall.isSmall(1.4f, 0.9f))` (R4B-LEVITATE-SMALL;
`isSmall(float width, float height)` is a static pure helper). Run red.

- [ ] **Step 2: `AirBall`**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Air spec ability 2, Air Ball (Novice). Canon: <i>air ball</i>; <i>fruit pie launch</i> (Gyatso and
 * Aang). PRIMARY throws a compressed sphere - knockback and off-balance; held, larger, slower,
 * heavier. MODIFIER {@link #LEVITATE} carries a small entity or item inside the ball; with a 4A
 * fruit pie in the off hand it launches the pie, harmlessly (ruling R4B-PIE; spec 8 "Air Ball's R
 * input throws one"). A spiral technique (R4B-SPIRAL). Animation (no still, pose ref 5.4): hands
 * orbit toward each other at chest height, the orbit tightens, the whole body turns and the ball
 * leaves the lead palm.
 */
public final class AirBall {
    public static final String ID = "avatarbending:air_ball";
    public static final String LEVITATE = "avatarbending:air_ball_levitate";
    static final float LOAD_RANGE = 8f;

    private AirBall() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirBall::ball);
        AirAbilities.add(registry, animations, LEVITATE, AirBall::levitate);
    }

    /** R4B-LEVITATE-SMALL: at most a 1x1-block box. */
    public static boolean isSmall(float width, float height) { return width <= 1.0f && height <= 1.0f; }

    static Vec3 chest(AirCast c) { return c.eye().add(c.look().scale(0.6)).add(0, -0.5, 0); }

    static void ball(AirCast c) {
        float p = c.charge();
        AirProjectileConstruct.launch(c.player(), c.abilityId(), chest(c),
                AirProjectileConstruct.Params.builder(c.look())
                        .speed(1.2 - 0.5 * p).range(c.range(16f)).hitRadius(0.4f + 0.5f * p)
                        .size(0.4f + 0.4f * p, 0.4f + 0.4f * p).damage(c.damage(2f + 3f * p))
                        .knockback(1.0f + p, 0.3f).offBalance(30 + Math.round(30f * p))
                        .gusts(true).editBudget(4).hit(AirLinks.Hit.SPIRAL)
                        .shape(AirProjectileConstruct.Shape.BALL).power(p).build());
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(chest(c), c.look());
    }

    static void levitate(AirCast c) {
        Entity load = pickLoad(c);
        AirProjectileConstruct ball = AirProjectileConstruct.launch(c.player(), c.abilityId(), chest(c),
                AirProjectileConstruct.Params.builder(c.look())
                        .speed(0.6).range(c.range(12f)).hitRadius(0.3f).size(0.4f, 0.4f)
                        .damage(0f).knockback(0.4f, 0.2f).hit(AirLinks.Hit.SPIRAL)
                        .shape(AirProjectileConstruct.Shape.BALL).power(c.charge()).build());
        if (load != null) ball.carry(load);
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(chest(c), c.look());
    }

    @Nullable
    private static Entity pickLoad(AirCast c) {
        ItemStack off = c.player().getOffhandItem();
        if (AirLinks.isFruitPie(off)) { // R4B-PIE: one pie from the off hand rides the ball
            ItemStack pie = off.split(1);
            Vec3 at = chest(c);
            ItemEntity item = new ItemEntity(c.level(), at.x, at.y, at.z, pie);
            item.setPickUpDelay(40);
            c.level().addFreshEntity(item);
            return item;
        }
        LivingEntity target = Targeting.raycastEntity(c.player(), LOAD_RANGE);
        if (target != null && !(target instanceof Player) && isSmall(target.getBbWidth(), target.getBbHeight())) return target;
        Vec3 eye = c.eye();
        Vec3 end = eye.add(c.look().scale(LOAD_RANGE));
        return c.level().getEntitiesOfClass(ItemEntity.class, new AABB(eye, end).inflate(1.0),
                        i -> i.getBoundingBox().inflate(0.5).clip(eye, end).isPresent())
                .stream().min(Comparator.comparingDouble(i -> i.distanceToSqr(eye))).orElse(null);
    }
}
```

- [ ] **Step 3: red -> hook (`AirBall.register(registry, animations);`) -> green.**

- [ ] **Step 4: GameTests** `gametest/air/AirBallGameTests.java` (imports as in Task 9 plus
`net.minecraft.world.InteractionHand`, `net.minecraft.world.effect.MobEffects`,
`net.minecraft.world.entity.animal.Chicken`, `net.minecraft.world.entity.item.ItemEntity`,
`net.minecraft.world.item.ItemStack`, `com.avatarbending.registry.AirItems`, `net.minecraft.world.phys.AABB`):

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirBallGameTests {
    private AirBallGameTests() {}

    @GameTest(template = "empty")
    public static void theBallKnocksBackAndThrowsOffBalance(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
        double z0 = husk.getZ();
        cast(p, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.ID, 0f);
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getZ() > z0 + 0.3, "knocked back");
            helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "off-balance (spec 2)");
        });
    }

    @GameTest(template = "empty")
    public static void levitateCarriesASmallCreatureInsideTheBall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(2, 2, 3));
        chicken.setNoGravity(true); // keep it on the look line until the ball takes it
        double z0 = chicken.getZ();
        cast(p, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.LEVITATE, 0f);
        helper.runAtTickTime(helper.getTick() + 8, () -> {
            helper.assertTrue(chicken.getZ() > z0 + 2.0, "the chicken rides the ball forward, z " + chicken.getZ());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aFruitPieInTheOffHandIsLaunchedHarmlessly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 7));
        float h0 = husk.getHealth();
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AirItems.FRUIT_PIE_ORANGE.get(), 2));
        cast(p, freshAirState(MasteryTier.NOVICE, AirBall.ID), AirBall.LEVITATE, 0f);
        helper.assertTrue(p.getOffhandItem().getCount() == 1, "exactly one pie leaves the hand");
        helper.assertFalse(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).isEmpty(), "the pie is in the air");
        helper.runAtTickTime(helper.getTick() + 30, () -> {
            helper.assertTrue(husk.getHealth() == h0, "the fruit pie launch is harmless (spec 8)");
            helper.succeed();
        });
    }
}
```

(`AirItems.FRUIT_PIE_ORANGE` is Plan 4A Task 5's id - D5; if 4A named it differently, use the
ledgered name.)

- [ ] **Step 5: Lang** - `"ability.avatarbending.air_ball": "Air Ball"`, `"ability.avatarbending.air_ball_levitate": "Air Ball: Levitate"`.

- [ ] **Step 6: Build; sabotage lines:**
`theBallKnocksBackAndThrowsOffBalance` <- delete `.offBalance(...)` from `ball`;
`levitateCarriesASmallCreatureInsideTheBall` <- delete `if (load != null) ball.carry(load);`;
`aFruitPieInTheOffHandIsLaunchedHarmlessly` <- in `levitate` use `.damage(3f)`.

- [ ] **Step 7: Commit** (`feat(air): Air Ball - spiral ball, levitation and the fruit pie launch`).

---

## Task 11: Air Shield (spec ability 3) and `AirGuard`

**Files:** `ability/air/AirShield.java`, `ability/air/AirGuard.java`; `test/.../AirShieldDefinitionTest.java`;
`AirAbilities` (+1); `gametest/air/AirShieldGameTests.java`; `en_us.json`.

- [ ] **Step 1: Definition test** - `assertFamily(AirShield.ID, AirShield.STANCE, AirShield.COCOON)` and
`assertEquals(MasteryTier.MASTER, AirTuning.of(AirShield.COCOON).tier())`. Run red.

- [ ] **Step 2: `AirShield`**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 3, Air Shield (Novice). Canon: <i>air shield</i>; <i>stunning stance</i>;
 * <i>air cocoon</i>; <i>cushion the forceful fist</i>. Not a block: gusts close to the body push
 * attacks aside. PRIMARY holds the shield (a GUARD channel): projectiles and other benders'
 * currents within the radius are turned aside, close attackers are pushed off, melee blows are
 * cushioned by half (AirGuard). MODIFIER {@link #STANCE}: stunning stance - for 3 s the next blow is
 * halved and its air returned at the attacker (R4B-STANCE). SHIFT {@link #COCOON} (Master): the air
 * cocoon - a jumping spin wrapped in wind, 1.5 s of full negation (R4B-COCOON). Spiral (R4B-SPIRAL).
 * Animation: AA-3 / AA-13 - forearm sweeping across the centreline while the rear foot steps around.
 */
public final class AirShield {
    public static final String ID = "avatarbending:air_shield";
    public static final String STANCE = "avatarbending:air_shield_stance";
    public static final String COCOON = "avatarbending:air_shield_cocoon";
    public static final float RADIUS = 2.5f;
    public static final int STANCE_TICKS = 60;
    public static final int COCOON_TICKS = 30;

    private AirShield() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirShield::shield);
        AirAbilities.add(registry, animations, STANCE, AirShield::stance);
        AirAbilities.add(registry, animations, COCOON, AirShield::cocoon);
    }

    static void shield(AirCast c) {
        float r = c.radius(RADIUS);
        VfxHandle vfx = c.ctx().vfx().startAnchored(AirVfx.shell(r * 0.6f, c.charge()));
        c.startChannel(new ShieldChannel(r, vfx), 20 + Math.round(60f * c.charge()));
        c.castPuff(c.hand(), c.look());
    }

    static void stance(AirCast c) {
        c.startChannel(new StanceChannel(), STANCE_TICKS);
        c.castPuff(c.hand(), c.look());
    }

    static void cocoon(AirCast c) {
        AirMotion.velocity(c.player(), c.player().getDeltaMovement().add(0, 0.42, 0)); // the jumping spin
        VfxHandle vfx = c.ctx().vfx().startAnchored(AirVfx.shell(1.2f, 1f));
        c.startChannel(new CocoonChannel(vfx), COCOON_TICKS);
        c.cue(AirLinks.Phase.WINDUP);
        c.castPuff(c.eye(), new Vec3(0, 1, 0));
    }

    /** Stunning stance's return: an air packet back at the attacker, owned by the bender. */
    static void returnBlast(ServerPlayer bender, LivingEntity attacker) {
        Vec3 dir = attacker.getBoundingBox().getCenter().subtract(bender.getEyePosition());
        if (dir.lengthSqr() < 1e-6) dir = bender.getLookAngle();
        AirProjectileConstruct.launch(bender, new ResourceLocation(STANCE), bender.getEyePosition().add(dir.normalize().scale(0.5)),
                AirProjectileConstruct.Params.builder(dir).speed(1.6).range(12).damage(2f).knockback(1.2f, 0.25f)
                        .hit(AirLinks.Hit.GUST).build());
        AirLinks.cueFor(bender.level(), bender.position(), ID, AirLinks.Phase.IMPACT);
    }

    static final class ShieldChannel implements AirChannel {
        private final float radius;
        private final VfxHandle vfx;

        ShieldChannel(float radius, VfxHandle vfx) {
            this.radius = radius;
            this.vfx = vfx;
        }

        @Override public Slot slot() { return Slot.GUARD; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            Vec3 centre = p.getBoundingBox().getCenter();
            for (Entity e : AirForce.incomingNear(p.serverLevel(), centre, radius, p)) AirForce.deflect(p, e, centre);
            if (age % 5 == 0) {
                for (LivingEntity e : Targeting.sphere(p.serverLevel(), p.position(), 1.4, p)) {
                    AirForce.push(p, e, AirForce.radial(p.position(), e.position(), 0.35, 0.1), AirLinks.Hit.SPIRAL);
                }
            }
            if (age % 30 == 1) AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.LOOP);
            return true;
        }

        @Override public void end(ServerPlayer p, ChannelRules.EndReason why) { vfx.stop(); }
    }

    static final class StanceChannel implements AirChannel {
        @Override public Slot slot() { return Slot.GUARD; }
        @Override public boolean tick(ServerPlayer p, int age) { return true; }
    }

    static final class CocoonChannel implements AirChannel {
        private final VfxHandle vfx;

        CocoonChannel(VfxHandle vfx) { this.vfx = vfx; }

        @Override public Slot slot() { return Slot.GUARD; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            Vec3 centre = p.getBoundingBox().getCenter();
            for (Entity e : AirForce.incomingNear(p.serverLevel(), centre, 3.0, p)) AirForce.deflect(p, e, centre);
            return true;
        }

        @Override public void end(ServerPlayer p, ChannelRules.EndReason why) { vfx.stop(); }
    }
}
```

`src/main/java/com/avatarbending/ability/air/AirGuard.java`:

```java
package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.bending.ChannelRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The air techniques that act when the BENDER is struck: Air Shield's cushion, stunning stance's
 * return, the cocoon's negation (and, from Task 24, a struck body ends a spiritual projection).
 * The listeners call public static seams the GameTests drive directly (plan deviation 16).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirGuard {
    /** CONSTANT: "cushion the forceful fist" halves a blow. */
    public static final float CUSHION = 0.5f;

    private AirGuard() {}

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && blocks(p, event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) event.setAmount(adjust(p, event.getSource(), event.getAmount()));
    }

    /** The cocoon negates everything except /kill and the void (R4B-COCOON). */
    public static boolean blocks(ServerPlayer p, DamageSource source) {
        return AirChannels.find(p, AirShield.CocoonChannel.class).isPresent()
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** The damage the bender actually takes. */
    public static float adjust(ServerPlayer p, DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity l && l != p && AirChannels.find(p, AirShield.StanceChannel.class).isPresent()) {
            AirShield.returnBlast(p, l);
            AirChannels.stop(p, null, AirChannel.Slot.GUARD, ChannelRules.EndReason.FINISHED);
            return amount * CUSHION;
        }
        if (isMelee(source) && AirChannels.find(p, AirShield.ShieldChannel.class).isPresent()) return amount * CUSHION;
        return amount;
    }

    static boolean isMelee(DamageSource s) {
        return s.getEntity() instanceof LivingEntity && s.getDirectEntity() == s.getEntity()
                && !s.is(DamageTypeTags.IS_PROJECTILE);
    }
}
```

- [ ] **Step 3: red -> hook (`AirShield.register(registry, animations);`) -> green.**

- [ ] **Step 4: GameTests** `gametest/air/AirShieldGameTests.java` (imports as before plus
`net.minecraft.world.entity.projectile.Arrow`, `com.avatarbending.ability.air.AirGuard`):

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirShieldGameTests {
    private AirShieldGameTests() {}

    @GameTest(template = "empty")
    public static void theShieldTurnsAnArrowAside(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
        Arrow arrow = new Arrow(helper.getLevel(), p.getX(), p.getY() + 1.0, p.getZ() + 2.0);
        arrow.setDeltaMovement(0, 0, -1.2); // flying straight at the bender
        helper.getLevel().addFreshEntity(arrow);
        cast(p, s, AirShield.ID, 0f);
        tickChannels(p, s, 1);
        helper.assertTrue(arrow.getDeltaMovement().z > 0, "the approaching arrow is turned back out, vz " + arrow.getDeltaMovement().z);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theShieldCushionsMeleeButNotArrows(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
        cast(p, s, AirShield.ID, 0f);
        float melee = AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 10f);
        Arrow arrow = new Arrow(helper.getLevel(), husk);
        float shot = AirGuard.adjust(p, helper.getLevel().damageSources().arrow(arrow, husk), 10f);
        helper.assertTrue(melee == 5f, "cushion the forceful fist: half, got " + melee);
        helper.assertTrue(shot == 10f, "arrows are deflected, not cushioned, got " + shot);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stunningStanceReturnsTheBlastAtTheAttacker(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 7));
        BenderState s = freshAirState(MasteryTier.NOVICE, AirShield.ID);
        cast(p, s, AirShield.STANCE, 0f);
        float taken = AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 8f);
        helper.assertTrue(taken == 4f, "the blow is halved, got " + taken);
        var returned = constructsOf(helper, p, AirProjectileConstruct.class);
        helper.assertTrue(returned.size() == 1 && returned.get(0).params().direction().z > 0.5, "the air goes back at the husk");
        helper.assertTrue(AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 8f) == 8f, "only the next blow");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCocoonNegatesAllButTheVoidAndOnlyBriefly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 6));
        BenderState s = freshAirState(MasteryTier.MASTER, AirShield.ID);
        helper.assertTrue(cast(p, s, AirShield.COCOON, 0f), "a master may cocoon");
        helper.assertTrue(AirGuard.blocks(p, helper.getLevel().damageSources().mobAttack(husk)), "full negation");
        helper.assertFalse(AirGuard.blocks(p, helper.getLevel().damageSources().fellOutOfWorld()), "never the void");
        tickChannels(p, s, AirShield.COCOON_TICKS + 1);
        helper.assertFalse(AirGuard.blocks(p, helper.getLevel().damageSources().mobAttack(husk)), "brief (spec)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCocoonIsMasterOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirShield.ID);
        helper.assertFalse(cast(p, s, AirShield.COCOON, 0f), "spec marks the cocoon (master): CastRules checks the variant's tier");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang** - air_shield, air_shield_stance, air_shield_cocoon names from `AirTuning`.

- [ ] **Step 6: Build; sabotage lines:**
`theShieldTurnsAnArrowAside` <- in `ShieldChannel.tick`, delete the deflect loop;
`theShieldCushionsMeleeButNotArrows` <- in `AirGuard.adjust`, drop `isMelee(source) &&`;
`stunningStanceReturnsTheBlastAtTheAttacker` <- delete the `AirShield.returnBlast(p, l);` line;
`theCocoonNegatesAllButTheVoidAndOnlyBriefly` <- in `blocks`, drop `&& !source.is(...)`;
`theCocoonIsMasterOnly` <- set `air_shield_cocoon`'s tier to NOVICE in `AirTuning` (also turns `AirTuningTest` red).

- [ ] **Step 7: Commit** (`feat(air): Air Shield - deflecting shield, stunning stance, master cocoon; AirGuard`).

---

## Task 12: Air Swipe (spec ability 4)

**Files:** `ability/air/AirSwipe.java`; `AirSwipeDefinitionTest` (`assertFamily(AirSwipe.ID, AirSwipe.REDIRECT, null)`);
`AirAbilities` (+1); `gametest/air/AirSwipeGameTests.java`; `en_us.json`.

- [ ] **Step 1-3: test red, implement, red "not registered", hook, green.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 4, Air Swipe (Novice). Canon: <i>air swipe</i> - a crescent-shaped wave of
 * compressed air (Aang against Azula during the invasion; Jinora knocking back the Lieutenant).
 * PRIMARY: a wide piercing crescent; held, wide enough to deflect colossal projectiles - every
 * projectile it crosses is sent along its heading as the bender's. It is also master spec 5.4's
 * "gale slice": it shears leaves, grass and flowers in its path and puts out what burns there.
 * MODIFIER {@link #REDIRECT}: every projectile or rival current in front, within reach, returns to
 * its sender. Animation: AA-5 (low lunge, the low-outside start), then the discus turn high-across.
 */
public final class AirSwipe {
    public static final String ID = "avatarbending:air_swipe";
    public static final String REDIRECT = "avatarbending:air_swipe_redirect";
    static final float REDIRECT_REACH = 4f;

    private AirSwipe() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirSwipe::swipe);
        AirAbilities.add(registry, animations, REDIRECT, AirSwipe::redirect);
    }

    static void swipe(AirCast c) {
        float p = c.charge();
        float half = Math.min(4f, c.radius(1.5f + 1.5f * p));
        AirProjectileConstruct.launch(c.player(), c.abilityId(), c.hand(),
                AirProjectileConstruct.Params.builder(c.look())
                        .speed(1.6).range(c.range(14f)).hitRadius(0.3f).size(half, 1.0f)
                        .damage(c.damage(2f + 2f * p)).knockback(0.9f + 0.6f * p, 0.2f)
                        .pierce(true).deflects(true).shears(true).gusts(true).editBudget(8 + Math.round(8f * p))
                        .hit(AirLinks.Hit.GUST).shape(AirProjectileConstruct.Shape.CRESCENT).power(p).build());
        c.ctx().vfx().play(AirVfx.crescent(c.hand().add(c.look()), c.look(), half, p));
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }

    static void redirect(AirCast c) {
        Vec3 eye = c.eye();
        Vec3 look = c.look();
        for (Entity e : AirForce.incomingNear(c.level(), eye, c.radius(REDIRECT_REACH), c.player())) {
            if (e.position().subtract(eye).dot(look) > 0) AirForce.returnToSender(c.player(), e);
        }
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), look);
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/AirSwipeGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSwipeGameTests {
    private AirSwipeGameTests() {}

    @GameTest(template = "empty")
    public static void theCrescentSweepsTwoTargetsAndShearsThePlantsInItsPath(GameTestHelper helper) {
        buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        LivingEntity a = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 1, 6));
        LivingEntity b = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 1, 6));
        helper.setBlock(new BlockPos(7, 1, 4), Blocks.POPPY);
        float ha = a.getHealth(), hb = b.getHealth();
        cast(p, freshAirState(MasteryTier.NOVICE, AirSwipe.ID), AirSwipe.ID, 0f);
        helper.succeedWhen(() -> {
            helper.assertTrue(a.getHealth() < ha && b.getHealth() < hb, "the crescent is wide: both struck");
            helper.assertTrue(helper.getBlockState(new BlockPos(7, 1, 4)).isAir(), "gale slice shears the flower");
        });
    }

    @GameTest(template = "empty")
    public static void theRedirectSendsAnArrowBackAtItsShooter(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity shooter = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(3, 1, 10));
        Arrow arrow = new Arrow(helper.getLevel(), shooter);
        arrow.setPos(p.getX(), p.getEyeY(), p.getZ() + 2.5);
        arrow.setDeltaMovement(0, 0, -1.0);
        helper.getLevel().addFreshEntity(arrow);
        cast(p, freshAirState(MasteryTier.NOVICE, AirSwipe.ID), AirSwipe.REDIRECT, 0f);
        helper.assertTrue(arrow.getDeltaMovement().z > 0.5, "it flies back toward the skeleton");
        helper.assertTrue(arrow.getOwner() == p, "and it is the bender's now");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`theCrescentSweepsTwoTargetsAndShearsThePlantsInItsPath` <- in `swipe`, `.size(0.2f, 1.0f)`;
`theRedirectSendsAnArrowBackAtItsShooter` <- in `AirForce.returnToSender`, delete `p.setOwner(bender);`.

- [ ] **Step 7: Commit** (`feat(air): Air Swipe - piercing gale-slice crescent and redirection`).

---

## Task 13: Air Pull (spec ability 5)

**Files:** `ability/air/AirPull.java`; `AirPullDefinitionTest` (`assertFamily(AirPull.ID, AirPull.AUGMENT, AirPull.GATHER)`);
`AirAbilities` (+1); `gametest/air/AirPullGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 5, Air Pull (Novice). Canon: <i>air pull / suction</i>; <i>air manipulation</i>
 * (augmenting thrown objects). PRIMARY yanks the entity on the look line toward the bender (Zaheer
 * recalling his staff). MODIFIER {@link #AUGMENT} adds momentum to the bender's own thrown things in
 * flight. SHIFT {@link #GATHER} pulls every loose item in range at once (Aang snatching up the
 * dropped fans on Kyoshi Island). Animation (no still): palm out, then a hooking retraction as the
 * bender spins away - the pull is the bender's own turn.
 */
public final class AirPull {
    public static final String ID = "avatarbending:air_pull";
    public static final String AUGMENT = "avatarbending:air_pull_augment";
    public static final String GATHER = "avatarbending:air_pull_gather";
    /** CONSTANT: an augmented projectile flies this much faster. */
    public static final double AUGMENT_FACTOR = 1.6;

    private AirPull() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirPull::pull);
        AirAbilities.add(registry, animations, AUGMENT, AirPull::augment);
        AirAbilities.add(registry, animations, GATHER, AirPull::gather);
    }

    static void pull(AirCast c) {
        float range = c.range(10f + 6f * c.charge());
        LivingEntity target = Targeting.raycastEntity(c.player(), range);
        if (target != null) {
            Vec3 toward = c.player().position().subtract(target.position());
            AirForce.push(c.player(), target, AirForce.along(toward, 0.8 + 0.6 * c.charge(), 0.25), AirLinks.Hit.GUST);
        }
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }

    static void augment(AirCast c) {
        float reach = c.range(24f);
        AABB box = c.player().getBoundingBox().inflate(reach);
        for (Projectile pr : c.level().getEntitiesOfClass(Projectile.class, box,
                pr -> pr.getOwner() == c.player() && pr.getDeltaMovement().lengthSqr() > 0.0025)) {
            AirMotion.velocity(pr, pr.getDeltaMovement().scale(AUGMENT_FACTOR));
        }
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }

    static void gather(AirCast c) {
        float r = c.radius(8f + 4f * c.charge());
        Vec3 home = c.player().position().add(0, 0.5, 0);
        for (Entity e : AirForce.looseNear(c.level(), home, r, c.player())) {
            if (!(e instanceof ItemEntity)) continue;
            AirForce.push(c.player(), e, AirForce.along(home.subtract(e.position()), 0.5 + 0.4 * c.charge(), 0.2), AirLinks.Hit.GUST);
        }
        c.ctx().vfx().play(AirVfx.ring(c.player().position(), r, c.charge()));
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/AirPullGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirPullGameTests {
    private AirPullGameTests() {}

    @GameTest(template = "empty")
    public static void thePullYanksTheTargetTowardTheBender(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 8));
        cast(p, freshAirState(MasteryTier.NOVICE, AirPull.ID), AirPull.ID, 0f);
        helper.assertTrue(husk.getDeltaMovement().z < -0.3, "pulled toward the bender (-Z), vz " + husk.getDeltaMovement().z);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gatherDrawsEveryLooseItemInRange(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        ItemEntity[] items = {
                new ItemEntity(helper.getLevel(), p.getX() + 4, p.getY() + 0.2, p.getZ(), new ItemStack(Items.STICK)),
                new ItemEntity(helper.getLevel(), p.getX() - 5, p.getY() + 0.2, p.getZ(), new ItemStack(Items.STICK)),
                new ItemEntity(helper.getLevel(), p.getX(), p.getY() + 0.2, p.getZ() + 4, new ItemStack(Items.STICK))};
        for (ItemEntity i : items) { i.setDeltaMovement(Vec3.ZERO); helper.getLevel().addFreshEntity(i); }
        cast(p, freshAirState(MasteryTier.NOVICE, AirPull.ID), AirPull.GATHER, 0f);
        for (ItemEntity i : items) {
            Vec3 toward = p.position().subtract(i.position());
            helper.assertTrue(i.getDeltaMovement().dot(toward) > 0, "every item moves toward the bender");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void augmentSpeedsTheBendersOwnArrowOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        Arrow mine = new Arrow(helper.getLevel(), p.getX(), p.getEyeY(), p.getZ() + 2);
        mine.setOwner(p);
        mine.setDeltaMovement(0, 0, 1.0);
        Arrow theirs = new Arrow(helper.getLevel(), p.getX() + 2, p.getEyeY(), p.getZ() + 2);
        theirs.setDeltaMovement(0, 0, 1.0);
        helper.getLevel().addFreshEntity(mine);
        helper.getLevel().addFreshEntity(theirs);
        cast(p, freshAirState(MasteryTier.NOVICE, AirPull.ID), AirPull.AUGMENT, 0f);
        helper.assertTrue(Math.abs(mine.getDeltaMovement().z - AirPull.AUGMENT_FACTOR) < 1e-6, "own arrow augmented");
        helper.assertTrue(theirs.getDeltaMovement().z == 1.0, "someone else's arrow untouched");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`thePullYanksTheTargetTowardTheBender` <- use `target.position().subtract(c.player().position())` (push away);
`gatherDrawsEveryLooseItemInRange` <- `float r = 1f;`;
`augmentSpeedsTheBendersOwnArrowOnly` <- drop `pr.getOwner() == c.player() &&`.

- [ ] **Step 7: Commit** (`feat(air): Air Pull - pull, augment, gather`).

---

## Task 14: Wind Run (spec ability 6)

**Files:** `ability/air/WindRun.java`; `WindRunDefinitionTest` (`assertFamily(WindRun.ID, WindRun.WALL, WindRun.WATER)` +
`assertEquals(MasteryTier.MASTER, AirTuning.of(WindRun.WATER).tier())`); `AirAbilities` (+1);
`gametest/air/WindRunGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirDamage;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 6, Wind Run (Adept). Canon: <i>enhanced speed / wind run</i>; <i>smooth stride</i>;
 * <i>cannonball</i>. A MOVEMENT channel (R4B-CHANNEL) that does NOT end on a re-press: casting Wind
 * Run again while running is the cannonball (ruling R4B-CANNONBALL - the spec's double-tap).
 * PRIMARY sprints far past normal speed with a smooth stride (+step height). MODIFIER {@link #WALL}
 * runs up vertical surfaces. SHIFT {@link #WATER} (Master; canon: a master can cross water briefly)
 * runs across water. Animation: body pitched forward past falling, arms trailing back and low; on a
 * wall the arms cut down and back each stride.
 */
public final class WindRun {
    public static final String ID = "avatarbending:wind_run";
    public static final String WALL = "avatarbending:wind_run_wall";
    public static final String WATER = "avatarbending:wind_run_water";
    /** CONSTANTs. */
    public static final double RUN_SPEED_BONUS = 1.0;
    public static final double WALL_CLIMB = 0.32;
    public static final double CANNONBALL_SPEED = 1.6;
    public static final float CANNONBALL_DAMAGE = 4f;

    private WindRun() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, WindRun::run);
        AirAbilities.add(registry, animations, WALL, c -> start(c, Mode.WALL));
        AirAbilities.add(registry, animations, WATER, c -> start(c, Mode.WATER));
    }

    enum Mode { RUN, WALL, WATER }

    static void run(AirCast c) {
        if (AirChannels.find(c.player(), RunChannel.class).isPresent()) {
            cannonball(c);
            return;
        }
        start(c, Mode.RUN);
    }

    static void start(AirCast c, Mode mode) {
        VfxHandle trail = c.ctx().vfx().startAnchored(AirVfx.shell(0.6f, c.charge()));
        c.startChannel(new RunChannel(mode, trail), 60 + Math.round(100f * c.charge()));
        c.castPuff(c.foot(), c.look());
    }

    static void cannonball(AirCast c) {
        Vec3 dir = c.horizontalLook();
        c.startChannel(new CannonballChannel(dir), 15); // replaces the run (same MOVEMENT slot)
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.eye(), dir);
    }

    static final class RunChannel implements AirChannel {
        private final Mode mode;
        private final VfxHandle trail;

        RunChannel(Mode mode, VfxHandle trail) {
            this.mode = mode;
            this.trail = trail;
        }

        @Override public Slot slot() { return Slot.MOVEMENT; }
        @Override public boolean endsOnRepress() { return false; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.speed(p, mode == Mode.RUN ? RUN_SPEED_BONUS : 0.6);
            AirMotion.step(p, 0.6); // smooth stride
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            Vec3 v = p.getDeltaMovement();
            if (mode == Mode.WALL && p.horizontalCollision) {
                AirMotion.velocity(p, new Vec3(v.x, WALL_CLIMB, v.z));
                p.resetFallDistance();
            }
            if (mode == Mode.WATER && !p.isUnderWater()) {
                BlockPos below = BlockPos.containing(p.getX(), p.getY() - 0.1, p.getZ());
                if (p.isInWater() || p.level().getFluidState(below).is(FluidTags.WATER)) {
                    AirMotion.velocity(p, new Vec3(v.x, p.isInWater() ? 0.12 : Math.max(0.0, v.y), v.z));
                    p.resetFallDistance();
                }
            }
            if (age % 30 == 1) AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.LOOP);
            AirVfx.keepAlive(trail, AirVfx.shell(0.6f, 0.5f), age);
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            AirMotion.clearSpeedAndStep(p);
            trail.stop();
        }
    }

    static final class CannonballChannel implements AirChannel {
        private final Vec3 dir;

        CannonballChannel(Vec3 dir) { this.dir = dir; }

        @Override public Slot slot() { return Slot.MOVEMENT; }
        @Override public boolean endsOnRepress() { return false; }

        @Override
        public void start(ServerPlayer p) { AirMotion.velocity(p, dir.scale(CANNONBALL_SPEED).add(0, 0.2, 0)); }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(0.8),
                    e -> e != p && e.isAlive() && !e.isSpectator())) {
                if (t.hurt(AirDamage.source(p), CANNONBALL_DAMAGE)) {
                    AirForce.push(p, t, AirForce.along(dir, 1.5, 0.4), AirLinks.Hit.GUST);
                }
                AirLinks.cueFor(p.level(), t.position(), ID, AirLinks.Phase.RELEASE);
                return false; // one impact ends the charge
            }
            return true;
        }
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/WindRunGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WindRunGameTests {
    private WindRunGameTests() {}

    private static double speedBonus(ServerPlayer p) {
        return AirMotion.modifierAmount(p, Attributes.MOVEMENT_SPEED, AirMotion.SPEED_ID);
    }

    @GameTest(template = "empty")
    public static void windRunDoublesSpeedAndThenGivesItBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.ID, 0f);
        helper.assertTrue(speedBonus(p) == WindRun.RUN_SPEED_BONUS, "running at +100%");
        tickChannels(p, s, 61);
        helper.assertTrue(speedBonus(p) == 0.0, "the run ends and the modifier is removed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void castingAgainWhileRunningIsTheCannonball(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 3));
        float h0 = husk.getHealth();
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.ID, 0f);
        for (int i = 0; i < 12; i++) s.cooldowns().tick(); // BenderCapability ticks cooldowns in real play
        helper.assertTrue(cast(p, s, WindRun.ID, 0f), "a recast while running is accepted");
        helper.assertTrue(p.getDeltaMovement().horizontalDistance() > 1.5, "launched like a cannonball");
        helper.assertTrue(speedBonus(p) == 0.0, "the run itself ended");
        tickChannels(p, s, 1);
        helper.assertTrue(husk.getHealth() < h0, "crashing into a target hurts it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theWallRunClimbsWhileTouchingAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.WALL, 0f);
        p.horizontalCollision = true;
        p.setDeltaMovement(0, -0.1, 0.2);
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y == WindRun.WALL_CLIMB, "running up the wall");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theWaterRunIsMasterOnlyAndKeepsTheBenderUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.WATER);
        ServerPlayer adept = caster(helper, 3, 1, 3, 0f, 0f);
        helper.assertFalse(cast(adept, freshAirState(MasteryTier.ADEPT, WindRun.ID), WindRun.WATER, 0f), "master only");
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.MASTER, WindRun.ID);
        cast(p, s, WindRun.WATER, 0f);
        p.setDeltaMovement(0, -0.5, 0.3);
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y >= 0, "running on the water's surface, vy " + p.getDeltaMovement().y);
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`windRunDoublesSpeedAndThenGivesItBack` <- in `RunChannel.end`, delete `AirMotion.clearSpeedAndStep(p);`;
`castingAgainWhileRunningIsTheCannonball` <- in `run`, delete the `if (AirChannels.find(...))` block;
`theWallRunClimbsWhileTouchingAWall` <- drop the `mode == Mode.WALL &&` branch's velocity line;
`theWaterRunIsMasterOnlyAndKeepsTheBenderUp` <- in the WATER branch, use `v.y` instead of `Math.max(0.0, v.y)`.

- [ ] **Step 7: Commit** (`feat(air): Wind Run - speed, wall run, master water run, cannonball recast`).

- [ ] **Batch B review** is after Task 14 (Batch A review after Task 11): dispatch one `sonnet`
reviewer per batch over that batch's commits; fix Critical/Important; ledger Minors.

---
## Task 15: Air Bomb (spec ability 7)

**Files:** `ability/air/AirBomb.java`; `AirBombDefinitionTest` (`assertFamily(AirBomb.ID, AirBomb.SHOCKWAVE, AirBomb.EXPLOSION)`,
`assertEquals(MasteryTier.MASTER, AirTuning.of(AirBomb.EXPLOSION).tier())`, and the pure
`assertTrue(AirBomb.radiusFor(6f, 1f, 2f) <= AirBomb.MAX_RADIUS && AirBomb.radiusFor(2f, 0f, 0f) < AirBomb.radiusFor(6f, 0f, 0f))`);
`AirAbilities` (+1); `gametest/air/AirBombGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.PushMath;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 7, Air Bomb (Adept). Canon: <i>air bomb</i>; <i>shockwave</i>; <i>explosion of air</i>.
 * PRIMARY arms the bomb: on the next landing from height (within 5 s) an outward current in ALL
 * directions, larger the further the fall and the tighter the hold. MODIFIER {@link #SHOCKWAVE}:
 * leap up, hurtle back down, land the bomb with extra radius. SHIFT {@link #EXPLOSION} (Master):
 * gather the air standing still and let it loose at once (moving weakens it). The blast pushes,
 * puts out fires and candles and scatters snow in its radius (R-WORLD). Animation (no still): arms
 * fling outward and down from a crossed chest, one frame of wide low stance; the explosion draws
 * everything in to the navel, then a full-body expansion.
 */
public final class AirBomb {
    public static final String ID = "avatarbending:air_bomb";
    public static final String SHOCKWAVE = "avatarbending:air_bomb_shockwave";
    public static final String EXPLOSION = "avatarbending:air_bomb_explosion";
    /** CONSTANTs. */
    public static final float MIN_FALL = 1.5f;
    public static final float BASE_RADIUS = 3f;
    public static final float MAX_RADIUS = 9f;
    public static final int ARM_TICKS = 100;
    static final int EDIT_BUDGET = 24;

    private AirBomb() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> arm(c, 0f, false));
        AirAbilities.add(registry, animations, SHOCKWAVE, AirBomb::shockwave);
        AirAbilities.add(registry, animations, EXPLOSION, AirBomb::explosion);
    }

    /** Radius of a landing blast: the fall height and the hold both widen it. Pure. */
    public static float radiusFor(float fall, float charge, float bonus) {
        float f = Float.isFinite(fall) ? Math.max(0f, fall) : 0f;
        float c = Float.isFinite(charge) ? Math.max(0f, Math.min(1f, charge)) : 0f;
        return Math.min(MAX_RADIUS, BASE_RADIUS + 0.5f * f + 2f * c + bonus);
    }

    static void arm(AirCast c, float bonus, boolean shock) {
        c.startChannel(new ArmedChannel(c.charge(), bonus, shock, c.ctx().vfx()), ARM_TICKS);
        c.cue(AirLinks.Phase.WINDUP);
        c.castPuff(c.player().position().add(0, 1, 0), new Vec3(0, -1, 0));
    }

    static void shockwave(AirCast c) {
        Vec3 v = c.player().getDeltaMovement();
        AirMotion.velocity(c.player(), new Vec3(v.x, 1.1, v.z)); // leap up...
        arm(c, 2f, true);                                        // ...and hurtle back down
    }

    static void explosion(AirCast c) {
        boolean still = c.player().getDeltaMovement().horizontalDistance() < 0.1;
        float r = Math.min(MAX_RADIUS, c.radius(4f + 3f * c.charge())) * (still ? 1f : 0.6f);
        detonate(c.player(), c.ctx().vfx(), r, c.charge());
        c.castPuff(c.player().position().add(0, 1, 0), new Vec3(0, 1, 0));
    }

    /** The outward current: living things and loose things blown away, fires out, snow scattered. */
    static void detonate(ServerPlayer p, VfxEmitter vfx, float radius, float power) {
        ServerLevel level = p.serverLevel();
        Vec3 centre = p.position();
        for (LivingEntity e : Targeting.sphere(level, centre, radius, p)) {
            double f = Math.max(0.3, PushMath.falloff(e.position().distanceTo(centre), radius));
            AirForce.push(p, e, AirForce.radial(centre, e.position(), (0.8 + 0.8 * power) * f, 0.35), AirLinks.Hit.GUST);
        }
        for (Entity e : AirForce.looseNear(level, centre, radius, p)) {
            AirForce.push(p, e, AirForce.radial(centre, e.position(), 0.6, 0.3), AirLinks.Hit.GUST);
        }
        BlockEditBudget edits = new BlockEditBudget(EDIT_BUDGET);
        BlockPos o = p.blockPosition();
        int r = (int) Math.ceil(radius);
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-r, -1, -r), o.offset(r, 1, r))) {
            if (edits.exhausted()) break;
            if (q.distToCenterSqr(centre) > radius * radius) continue; // area sample, not a ray seed
            BlockPos at = q.immutable();
            AirWorldEdit.extinguish(level, p, at, Direction.UP, edits);
            AirWorldEdit.scatterSnow(level, p, at, Direction.UP, edits);
        }
        vfx.play(AirVfx.ring(centre.add(0, 0.2, 0), radius, power));
        AirLinks.cueFor(level, centre, ID, AirLinks.Phase.IMPACT);
    }

    static final class ArmedChannel implements AirChannel {
        private final float power;
        private final float bonus;
        private final boolean shock;
        private final VfxEmitter vfx;
        private float fall;
        private boolean dived;

        ArmedChannel(float power, float bonus, boolean shock, VfxEmitter vfx) {
            this.power = power;
            this.bonus = bonus;
            this.shock = shock;
            this.vfx = vfx;
        }

        @Override public Slot slot() { return Slot.ARMED; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (!p.onGround()) {
                fall = Math.max(fall, p.fallDistance);
                Vec3 v = p.getDeltaMovement();
                if (shock && !dived && age > 4 && (v.y <= 0 || age > 12)) {
                    AirMotion.velocity(p, new Vec3(v.x, -1.6, v.z));
                    dived = true;
                }
                return true;
            }
            if (age <= 2) return true; // the launch tick may still read as grounded
            if (fall >= MIN_FALL) {
                detonate(p, vfx, radiusFor(fall, power, bonus), power);
                return false;
            }
            return true; // standing: still armed until the window closes
        }
    }
}
```

(`Vec3i.distToCenterSqr(Position)` exists in 1.20.1 - javap verified.)

- [ ] **Step 4: GameTests** `gametest/air/AirBombGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirBombGameTests {
    private AirBombGameTests() {}

    @GameTest(template = "empty")
    public static void landingFromHeightBlowsEverythingOutward(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6));
        helper.setBlock(new BlockPos(6, 1, 6), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        cast(p, s, AirBomb.ID, 0f);
        p.setOnGround(false);
        p.fallDistance = 5f;
        tickChannels(p, s, 3);
        helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01, "nothing happens in the air");
        p.setOnGround(true);
        p.fallDistance = 0f; // vanilla resets it on landing
        tickChannels(p, s, 1);
        helper.assertTrue(husk.getDeltaMovement().x > 0.2, "the husk to the east is blown east, vx " + husk.getDeltaMovement().x);
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 6)).isAir(), "the snow layer is scattered");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noFallNoBomb(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        cast(p, s, AirBomb.ID, 0f);
        p.setOnGround(true);
        tickChannels(p, s, 20);
        helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01, "it needs a landing from height (spec 7)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theExplosionIsImmediateAndMasterOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer adept = caster(helper, 7, 1, 6, 0f, 0f);
        helper.assertFalse(cast(adept, freshAirState(MasteryTier.ADEPT, AirBomb.ID), AirBomb.EXPLOSION, 0f), "master only");
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6));
        cast(p, freshAirState(MasteryTier.MASTER, AirBomb.ID), AirBomb.EXPLOSION, 1f);
        helper.assertTrue(husk.getDeltaMovement().x > 0.2, "an explosion of air, no landing needed");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`landingFromHeightBlowsEverythingOutward` <- in `ArmedChannel.tick`, change `fall >= MIN_FALL` to `fall >= 50f`;
`noFallNoBomb` <- change `if (fall >= MIN_FALL)` to `if (true)`;
`theExplosionIsImmediateAndMasterOnly` <- in `explosion`, delete the `detonate(...)` call.

- [ ] **Step 7: Commit** (`feat(air): Air Bomb - landing blast, shockwave, master explosion of air`).

---

## Task 16: Breath of Wind (spec ability 8) - arms raised, per the pose reference

**Files:** `ability/air/BreathOfWind.java`; `BreathOfWindDefinitionTest`
(`assertFamily(BreathOfWind.ID, BreathOfWind.AMPLIFY, BreathOfWind.TWISTING)` and
`assertEquals(2 * com.avatarbending.item.air.BisonWhistleItem.CALL_RANGE, BreathOfWind.WHISTLE_RANGE, 1e-9)`);
`AirAbilities` (+1); `gametest/air/BreathOfWindGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.ConeSampler;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.TargetingMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 8, Breath of Wind (Adept). Canon: <i>breath of wind</i>; <i>twisting wind</i>.
 * PRIMARY (a STREAM channel): a held breath. Below {@link #GALE_AT} a narrow jet precise enough to
 * strike one candle among many; held longer a wide gale-force gust that blows people back, puts out
 * fires, scatters snow and cools lava and magma into basalt (ruling R4B-MAGMA). MODIFIER
 * {@link #AMPLIFY}: amplifies a bison whistle in hand to {@link #WHISTLE_RANGE} (Aang whistling
 * across Ba Sing Se), else rings every wind chime nearby (R4B-AMPLIFY). SHIFT {@link #TWISTING}:
 * Yangchen's twisting wind - an airbending-powered shout that staggers everyone around.
 *
 * <p>Animation (ruling R4B-BREATH-ARMS): pose reference AA-7 - in the show Aang raises BOTH ARMS on
 * the inhale. That overrides the air spec's "zero arm motion" wording; the mechanics are unchanged.
 */
public final class BreathOfWind {
    public static final String ID = "avatarbending:breath_of_wind";
    public static final String AMPLIFY = "avatarbending:breath_of_wind_amplify";
    public static final String TWISTING = "avatarbending:breath_of_wind_twisting";
    /** CONSTANTs. */
    public static final float GALE_AT = 0.6f;
    public static final float JET_RANGE = 12f;
    public static final float GALE_RANGE = 10f;
    public static final float GALE_HALF_ANGLE = 30f;
    public static final int EDIT_BUDGET = 24;
    public static final int LAVA_BUDGET = 9;
    public static final double WHISTLE_RANGE = 96.0;
    public static final int CHIME_RADIUS = 12;
    public static final float TWIST_RADIUS = 6f;

    private BreathOfWind() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, BreathOfWind::breathe);
        AirAbilities.add(registry, animations, AMPLIFY, BreathOfWind::amplify);
        AirAbilities.add(registry, animations, TWISTING, BreathOfWind::twisting);
    }

    static void breathe(AirCast c) {
        boolean gale = c.charge() >= GALE_AT;
        float range = c.range(gale ? GALE_RANGE : JET_RANGE);
        float half = gale ? GALE_HALF_ANGLE : 4f;
        VfxHandle vfx = c.ctx().vfx().startAnchored(AirVfx.stream(c.look(), range, half));
        c.startChannel(new BreathChannel(gale, range, vfx), gale ? 40 : 15);
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.mouth(), c.look());
    }

    static void amplify(AirCast c) {
        if (AirLinks.holdsWhistle(c.player())) AirLinks.blowWhistle(c.player(), WHISTLE_RANGE);
        else AirLinks.ringChimesNear(c.level(), c.player().blockPosition(), CHIME_RADIUS, c.player());
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.mouth(), c.look());
    }

    static void twisting(AirCast c) {
        float r = c.radius(TWIST_RADIUS);
        for (LivingEntity e : Targeting.sphere(c.level(), c.player().position(), r, c.player())) {
            AirForce.push(c.player(), e, AirForce.radial(c.player().position(), e.position(), 0.3, 0.1), AirLinks.Hit.GUST);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
        }
        Vec3 head = c.eye();
        c.ctx().vfx().play(AirVfx.ring(head, r * 0.5f, c.charge()));
        c.ctx().vfx().play(AirVfx.ring(head, r, c.charge()));
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.mouth(), c.look());
    }

    static final class BreathChannel implements AirChannel {
        private final boolean gale;
        private final float range;
        private final VfxHandle vfx;
        private final BlockEditBudget edits = new BlockEditBudget(EDIT_BUDGET);
        private final BlockEditBudget lava = new BlockEditBudget(LAVA_BUDGET);

        BreathChannel(boolean gale, float range, VfxHandle vfx) {
            this.gale = gale;
            this.range = range;
            this.vfx = vfx;
        }

        @Override public Slot slot() { return Slot.STREAM; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age % 2 == 1) {
                if (gale) gale(p, age);
                else jet(p);
            }
            if (age % 5 == 0) vfx.update(AirVfx.stream(p.getLookAngle(), range, gale ? GALE_HALF_ANGLE : 4f));
            return true;
        }

        /** Precise enough to strike one candle among many: only the exact block the breath meets. */
        private void jet(ServerPlayer p) {
            ServerLevel level = p.serverLevel();
            Vec3 look = p.getLookAngle();
            BlockHitResult hit = Targeting.raycastBlock(p, range);
            if (hit.getType() == HitResult.Type.BLOCK) {
                AirWorldEdit.extinguish(level, p, hit.getBlockPos(), hit.getDirection(), edits);
                AirWorldEdit.extinguish(level, p, hit.getBlockPos().relative(hit.getDirection()), hit.getDirection(), edits);
                AirLinks.templeBlock(level, hit.getBlockPos(), p, 0.3f, AirLinks.Hit.GUST, look);
            }
            LivingEntity target = Targeting.raycastEntity(p, range);
            if (target != null) AirForce.push(p, target, AirForce.along(look, 0.35, 0.05), AirLinks.Hit.GUST);
        }

        private void gale(ServerPlayer p, int age) {
            ServerLevel level = p.serverLevel();
            Vec3 look = p.getLookAngle();
            for (LivingEntity e : Targeting.cone(p, range, GALE_HALF_ANGLE)) {
                AirForce.push(p, e, AirForce.along(look, 0.55, 0.1), AirLinks.Hit.GUST);
            }
            for (Entity e : AirForce.looseInCone(p, range, GALE_HALF_ANGLE)) {
                AirForce.push(p, e, AirForce.along(look, 0.5, 0.1), AirLinks.Hit.GUST);
            }
            if (age % 10 != 1 || (edits.exhausted() && lava.exhausted())) return;
            Vec3 eye = p.getEyePosition();
            for (TargetingMath.Vec v : ConeSampler.blockCentres(new TargetingMath.Vec(eye.x, eye.y, eye.z),
                    new TargetingMath.Vec(look.x, look.y, look.z), range, GALE_HALF_ANGLE)) {
                BlockPos q = BlockPos.containing(v.x(), v.y(), v.z()); // cone sample (block centre), not a ray seed
                AirWorldEdit.extinguish(level, p, q, Direction.UP, edits);
                AirWorldEdit.scatterSnow(level, p, q, Direction.UP, edits);
                AirWorldEdit.coolLava(level, p, q, Direction.UP, lava);
                if (edits.exhausted() && lava.exhausted()) break;
            }
        }

        @Override public void end(ServerPlayer p, ChannelRules.EndReason why) { vfx.stop(); }
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/BreathOfWindGameTests.java` (extra imports:
`net.minecraft.world.level.block.state.properties.BlockStateProperties`, `net.minecraft.world.InteractionHand`,
`net.minecraft.world.item.ItemStack`, `net.minecraft.world.entity.animal.Cow`, `com.avatarbending.registry.AirItems`,
`com.avatarbending.item.air.BisonWhistleItem`):

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BreathOfWindGameTests {
    private BreathOfWindGameTests() {}

    @GameTest(template = "empty")
    public static void theJetBlowsOutOneCandleAndSparesItsNeighbour(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // Aim from the eye (3.5, 2.62, 1.5) at the candle's centre (3.5, ~1.19, 7.5): pitch atan(1.43/6) = 13.4 deg.
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 13.4f);
        helper.setBlock(new BlockPos(3, 1, 7), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        helper.setBlock(new BlockPos(4, 1, 7), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        BenderState s = freshAirState(MasteryTier.ADEPT, BreathOfWind.ID);
        cast(p, s, BreathOfWind.ID, 0f);
        tickChannels(p, s, 1);
        helper.assertFalse(helper.getBlockState(new BlockPos(3, 1, 7)).getValue(BlockStateProperties.LIT), "the aimed candle is out");
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 7)).getValue(BlockStateProperties.LIT), "precise: its neighbour still burns");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theGaleCoolsLavaAndBlowsPeopleBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 30f);
        helper.setBlock(new BlockPos(3, 0, 4), Blocks.LAVA); // in the floor, inside the 30 deg cone
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        BenderState s = freshAirState(MasteryTier.ADEPT, BreathOfWind.ID);
        cast(p, s, BreathOfWind.ID, 1f);
        tickChannels(p, s, 2);
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 0, 4)).is(Blocks.BASALT), "the gale cools magma into rock (R4B-MAGMA)");
        helper.assertTrue(husk.getDeltaMovement().z > 0.3, "gale-force gust");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twistingWindStaggersEveryoneAround(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity a = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
        LivingEntity b = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 1, 6));
        cast(p, freshAirState(MasteryTier.ADEPT, BreathOfWind.ID), BreathOfWind.TWISTING, 0f);
        for (LivingEntity e : new LivingEntity[] {a, b}) {
            helper.assertTrue(e.hasEffect(MobEffects.CONFUSION) && e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "staggered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anAmplifiedWhistleIsHeard(GameTestHelper helper) {
        buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(10, 1, 9));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.BISON_WHISTLE.get()));
        cast(p, freshAirState(MasteryTier.ADEPT, BreathOfWind.ID), BreathOfWind.AMPLIFY, 0f);
        helper.assertTrue(cow.getPersistentData().contains(BisonWhistleItem.HEARD_KEY), "the animal reacted to the whistle (4A)");
        helper.succeed();
    }
}
```

(The whistle test depends on 4A Task 5's `HEARD_KEY` contract - D5; if 4A records the reaction
differently, assert on its ledgered marker.)

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`theJetBlowsOutOneCandleAndSparesItsNeighbour` <- in `jet`, delete the first `extinguish(... hit.getBlockPos() ...)` line;
`theGaleCoolsLavaAndBlowsPeopleBack` <- in `gale`, delete the `coolLava` line;
`twistingWindStaggersEveryoneAround` <- delete the `CONFUSION` effect line;
`anAmplifiedWhistleIsHeard` <- in `amplify`, swap the branches.

- [ ] **Step 7: Commit** (`feat(air): Breath of Wind - jet, gale (cools lava), amplify, twisting wind; arms raised per AA-7`).

---

## Task 17: Directed Funnel (spec ability 9) and `AirFunnelConstruct`

**Files:** `entity/air/AirFunnelConstruct.java`; `registry/AirAbilityEntities` (+`AIR_FUNNEL`);
`client/air/AirConstructRenderers` (+1 line); `ability/air/DirectedFunnel.java`;
`DirectedFunnelDefinitionTest` (`assertFamily(DirectedFunnel.ID, DirectedFunnel.AIM, DirectedFunnel.RETURNING)`);
`AirAbilities` (+1); `gametest/air/DirectedFunnelGameTests.java`; `en_us.json` (+ `entity.avatarbending.air_funnel`: "Directed Funnel").

- [ ] **Step 1: Register the type** (in `AirAbilityEntities`):

```java
    /** {@code avatarbending:air_funnel}: Directed Funnel's spiral barrel. Static; tracked 4 chunks. */
    public static final RegistryObject<EntityType<AirFunnelConstruct>> AIR_FUNNEL =
            ENTITY_TYPES.register("air_funnel", () ->
                    EntityType.Builder.<AirFunnelConstruct>of(AirFunnelConstruct::new, MobCategory.MISC)
                            .sized(1.0f, 1.0f).fireImmune().clientTrackingRange(4).updateInterval(5)
                            .build("air_funnel"));
```

and in `AirConstructRenderers.register`: `event.registerEntityRenderer(AirAbilityEntities.AIR_FUNNEL.get(), NoopRenderer::new);`

- [ ] **Step 2: `AirFunnelConstruct`**

```java
package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirForce;
import com.avatarbending.ability.air.AirMotion;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.core.air.bending.AirDamage;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Directed Funnel's barrel (air spec ability 9; Aang's coal cannon): a horizontal spiral of air
 * hanging in place. Items, falling blocks and projectiles that drift into the intake are fired out of
 * the muzzle along {@link #axis()}; for {@link #SHOT_TICKS} a fired item strikes the first living thing
 * it touches. A server-side construct; its look is the VfxSpec seam.
 */
public class AirFunnelConstruct extends BendingConstruct {
    /** CONSTANTs. */
    public static final double LENGTH = 3.0;
    public static final double MOUTH_RADIUS = 1.0;
    public static final double LAUNCH_SPEED = 1.8;
    public static final float SHOT_DAMAGE = 3f;
    public static final int SHOT_TICKS = 20;

    private Vec3 axis = new Vec3(0, 0, 1);
    @Nullable private VfxHandle vfx;
    private final Map<UUID, Integer> shots = new HashMap<>();

    public AirFunnelConstruct(EntityType<? extends AirFunnelConstruct> type, Level level) { super(type, level); }

    public static AirFunnelConstruct place(ServerPlayer owner, ResourceLocation abilityId, Vec3 centre, Vec3 axis, int lifeTicks) {
        return BendingConstruct.spawn(owner.serverLevel(), AirAbilityEntities.AIR_FUNNEL.get(), owner, abilityId, centre, lifeTicks,
                e -> e.axis = axis.lengthSqr() > 1e-6 ? axis.normalize() : new Vec3(0, 0, 1));
    }

    public Vec3 axis() { return axis; }
    public Vec3 intake() { return position().subtract(axis.scale(LENGTH / 2)); }
    public Vec3 muzzle() { return position().add(axis.scale(LENGTH / 2)); }

    /** Directed Funnel's R: steer the mouth. */
    public void aim(Vec3 direction) {
        if (direction.lengthSqr() < 1e-6) return;
        axis = direction.normalize();
        if (vfx != null) vfx.update(AirVfx.funnel(axis, (float) LENGTH));
    }

    private static boolean feedable(Entity e) {
        return e.isAlive() && (e instanceof ItemEntity || e instanceof FallingBlockEntity || e instanceof Projectile);
    }

    @Override
    protected void constructTick() {
        if (!(level() instanceof ServerLevel level)) return;
        if (vfx == null) vfx = vfx().startAnchored(AirVfx.funnel(axis, (float) LENGTH));
        ServerPlayer owner = owner();
        Vec3 in = intake();
        for (Entity e : level.getEntities(this, new AABB(in, in).inflate(MOUTH_RADIUS), AirFunnelConstruct::feedable)) {
            if (shots.containsKey(e.getUUID())) continue;
            Vec3 m = muzzle();
            e.setPos(m.x, m.y, m.z);
            if (e instanceof Projectile) AirForce.redirectAlong(owner, e, axis);
            else AirMotion.velocity(e, axis.scale(LAUNCH_SPEED));
            shots.put(e.getUUID(), SHOT_TICKS);
        }
        Iterator<Map.Entry<UUID, Integer>> it = shots.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> shot = it.next();
            Entity e = level.getEntity(shot.getKey());
            if (e == null || !e.isAlive() || shot.getValue() <= 0) {
                it.remove();
                continue;
            }
            shot.setValue(shot.getValue() - 1);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(0.2),
                    t -> t.isAlive() && !t.isSpectator() && !isOwner(t))) {
                if (damageOnce(target, SHOT_DAMAGE, AirDamage.source(level, this, owner))) {
                    AirForce.push(owner, target, AirForce.along(e.getDeltaMovement(), 0.6, 0.2), AirLinks.Hit.SPIRAL);
                }
                it.remove();
                break;
            }
        }
        if (tickCount % 30 == 1) {
            ResourceLocation id = abilityId();
            if (id != null) AirLinks.cueFor(level, position(), AirLinks.familyOf(id.toString()), AirLinks.Phase.LOOP);
        }
        if (vfx != null) AirVfx.keepAlive(vfx, AirVfx.funnel(axis, (float) LENGTH), tickCount);
    }

    @Override
    protected void onExpire() {
        if (vfx != null) vfx.stop();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("AxisX", axis.x);
        tag.putDouble("AxisY", axis.y);
        tag.putDouble("AxisZ", axis.z);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Vec3 a = new Vec3(tag.getDouble("AxisX"), tag.getDouble("AxisY"), tag.getDouble("AxisZ"));
        axis = Double.isFinite(a.lengthSqr()) && a.lengthSqr() > 1e-6 ? a.normalize() : new Vec3(0, 0, 1);
        vfx = null;
    }
}
```

- [ ] **Step 3: test red, then `DirectedFunnel`, red "not registered", hook, green.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.entity.air.AirFunnelConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * Air spec ability 9, Directed Funnel (Adept). Canon: <i>directed funnel</i> (Aang's coal cannon);
 * <i>returning wind</i>. PRIMARY places the funnel - a cannon barrel - in front of the bender (one at
 * a time, R4B-FUNNEL-ONE). MODIFIER {@link #AIM} steers its mouth to where the bender looks. SHIFT
 * {@link #RETURNING}: race in a circle to raise a cyclone that catches arrows and hurled objects and
 * sends them back (a GUARD channel around the bender). Spiral (R4B-SPIRAL). Animation: AA-6.
 */
public final class DirectedFunnel {
    public static final String ID = "avatarbending:directed_funnel";
    public static final String AIM = "avatarbending:directed_funnel_aim";
    public static final String RETURNING = "avatarbending:directed_funnel_returning";
    /** CONSTANTs. */
    public static final float RETURN_RADIUS = 3.5f;
    static final double AIM_REACH = 24;

    private DirectedFunnel() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, DirectedFunnel::place);
        AirAbilities.add(registry, animations, AIM, DirectedFunnel::aim);
        AirAbilities.add(registry, animations, RETURNING, DirectedFunnel::returning);
    }

    static void place(AirCast c) {
        for (AirFunnelConstruct old : c.level().getEntitiesOfClass(AirFunnelConstruct.class,
                c.player().getBoundingBox().inflate(64), f -> c.player().getUUID().equals(f.ownerId()))) {
            old.discard();
        }
        Vec3 centre = c.eye().add(c.look().scale(2.5)).add(0, -0.4, 0);
        AirFunnelConstruct.place(c.player(), c.abilityId(), centre, c.look(), 200 + Math.round(200f * c.charge()));
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }

    static void aim(AirCast c) {
        c.level().getEntitiesOfClass(AirFunnelConstruct.class, c.player().getBoundingBox().inflate(AIM_REACH),
                        f -> c.player().getUUID().equals(f.ownerId()))
                .stream().min(Comparator.comparingDouble(f -> f.distanceToSqr(c.player())))
                .ifPresent(f -> f.aim(c.look()));
        c.castPuff(c.hand(), c.look());
    }

    static void returning(AirCast c) {
        float r = c.radius(RETURN_RADIUS);
        VfxHandle vfx = c.ctx().vfx().startAnchored(AirVfx.column(r, 3f, c.charge()));
        c.startChannel(new ReturningWindChannel(r, vfx), 80 + Math.round(80f * c.charge()));
        c.castPuff(c.eye(), new Vec3(0, 1, 0));
    }

    static final class ReturningWindChannel implements AirChannel {
        private final float radius;
        private final VfxHandle vfx;

        ReturningWindChannel(float radius, VfxHandle vfx) {
            this.radius = radius;
            this.vfx = vfx;
        }

        @Override public Slot slot() { return Slot.GUARD; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            Vec3 centre = p.getBoundingBox().getCenter();
            for (Entity e : AirForce.incomingNear(p.serverLevel(), centre, radius, p)) AirForce.returnToSender(p, e);
            if (age % 2 == 0) {
                for (Entity e : p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre, centre).inflate(radius))) {
                    AirForce.push(p, e, AirForce.v3(com.avatarbending.core.air.bending.PushMath.swirl(
                            AirForce.v(centre), AirForce.v(e.position()), 0.25, radius * 0.7, 0.05, 0.02)), AirLinks.Hit.SPIRAL);
                }
            }
            if (age % 30 == 1) AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.LOOP);
            AirVfx.keepAlive(vfx, AirVfx.column(radius, 3f, 0.5f), age);
            return true;
        }

        @Override public void end(ServerPlayer p, ChannelRules.EndReason why) { vfx.stop(); }
    }
}
```

(`AirForce.v` / `AirForce.v3` are package-private helpers from Task 4; this class is in the same package.)

- [ ] **Step 4: GameTests** `gametest/air/DirectedFunnelGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class DirectedFunnelGameTests {
    private DirectedFunnelGameTests() {}

    @GameTest(template = "empty")
    public static void anItemFedIntoTheFunnelIsFiredOutOfTheMuzzle(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        cast(p, freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID), DirectedFunnel.ID, 0f);
        AirFunnelConstruct funnel = constructsOf(helper, p, AirFunnelConstruct.class).get(0);
        Vec3 in = funnel.intake();
        ItemEntity coal = new ItemEntity(helper.getLevel(), in.x, in.y, in.z, new ItemStack(Items.COAL));
        coal.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(coal);
        helper.succeedWhen(() -> helper.assertTrue(coal.getDeltaMovement().dot(funnel.axis()) > 1.0,
                "the coal cannon fires it along the barrel"));
    }

    @GameTest(template = "empty")
    public static void aimTurnsTheFunnelToWhereTheBenderLooks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.ID, 0f);
        p.setYRot(-90f); // now looking +X
        cast(p, s, DirectedFunnel.AIM, 0f);
        AirFunnelConstruct funnel = constructsOf(helper, p, AirFunnelConstruct.class).get(0);
        helper.assertTrue(funnel.axis().x > 0.99, "the mouth follows the look, axis " + funnel.axis());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void returningWindSendsArrowsBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity shooter = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(3, 1, 10));
        BenderState s = freshAirState(MasteryTier.ADEPT, DirectedFunnel.ID);
        cast(p, s, DirectedFunnel.RETURNING, 0f);
        Arrow arrow = new Arrow(helper.getLevel(), shooter);
        arrow.setPos(p.getX(), p.getY() + 1, p.getZ() + 2);
        arrow.setDeltaMovement(0, 0, -1.0);
        helper.getLevel().addFreshEntity(arrow);
        tickChannels(p, s, 1);
        helper.assertTrue(arrow.getDeltaMovement().z > 0.5 && arrow.getOwner() == p, "caught and sent back, now the bender's");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`anItemFedIntoTheFunnelIsFiredOutOfTheMuzzle` <- in `AirFunnelConstruct.constructTick`, delete `else AirMotion.velocity(e, axis.scale(LAUNCH_SPEED));`;
`aimTurnsTheFunnelToWhereTheBenderLooks` <- in `aim`, delete `.ifPresent(...)`'s body call;
`returningWindSendsArrowsBack` <- in `ReturningWindChannel.tick`, delete the `returnToSender` loop.

- [ ] **Step 7: Commit** (`feat(air): Directed Funnel - coal-cannon funnel, aim, returning wind`).

- [ ] **Batch C review** after this task.

---

## Task 18: Aircupressure (spec ability 10)

**Files:** `ability/air/Aircupressure.java`; `AircupressureDefinitionTest` (`assertFamily(Aircupressure.ID, Aircupressure.CATCH, null)`);
`AirAbilities` (+1); `gametest/air/AircupressureGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 10, Aircupressure (Adept). Canon: <i>aircupressure</i> (Tagah). PRIMARY fires a
 * burst of tiny compressed air missiles flicked from two twirled fingers - 3, or 5 at full hold -
 * one every 2 ticks (a STREAM channel); each staggers what it hits. MODIFIER {@link #CATCH}: canon
 * names its own counter - an open palm catches incoming air bullets (any rival air current within
 * reach) and the caught air feeds the next technique: {@link #CATCH_REFUND} chi per bullet.
 * Animation (no still): almost still; only the wrist and two fingers twirl, then the flick.
 */
public final class Aircupressure {
    public static final String ID = "avatarbending:aircupressure";
    public static final String CATCH = "avatarbending:aircupressure_catch";
    /** CONSTANTs. */
    public static final float CATCH_REFUND = 4f;
    public static final float CATCH_REACH = 4f;

    private Aircupressure() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, Aircupressure::burst);
        AirAbilities.add(registry, animations, CATCH, Aircupressure::catchBullets);
    }

    static void burst(AirCast c) {
        int count = 3 + Math.round(2f * c.charge());
        Shot shot = new Shot(c.abilityId(), c.range(20f), c.damage(1.5f));
        shot.fire(c.player());
        if (count > 1) c.startChannel(new BurstChannel(shot, count - 1), 2 * (count - 1));
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }

    static void catchBullets(AirCast c) {
        int caught = 0;
        AABB reach = c.player().getBoundingBox().inflate(c.radius(CATCH_REACH));
        for (AirProjectileConstruct bullet : c.level().getEntitiesOfClass(AirProjectileConstruct.class, reach,
                b -> !c.player().getUUID().equals(b.ownerId()))) {
            bullet.discard();
            caught++;
        }
        if (caught > 0) {
            c.state().chi().refund(CATCH_REFUND * caught);
            c.cue(AirLinks.Phase.IMPACT);
        }
        c.castPuff(c.hand(), c.look());
    }

    /** One bullet, fired from wherever the hand is now. */
    record Shot(ResourceLocation abilityId, float range, float damage) {
        void fire(ServerPlayer p) {
            Vec3 look = p.getLookAngle();
            Vec3 hand = p.getEyePosition().add(look.scale(0.5)).add(0, -0.35, 0);
            AirProjectileConstruct.launch(p, abilityId, hand, AirProjectileConstruct.Params.builder(look)
                    .speed(2.6).range(range).hitRadius(0.15f).size(0.08f, 0.08f).damage(damage)
                    .knockback(0.15f, 0f).offBalance(30).hit(AirLinks.Hit.GUST)
                    .shape(AirProjectileConstruct.Shape.BULLET).build());
        }
    }

    static final class BurstChannel implements AirChannel {
        private final Shot shot;
        private int left;

        BurstChannel(Shot shot, int left) {
            this.shot = shot;
            this.left = left;
        }

        @Override public Slot slot() { return Slot.STREAM; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age % 2 == 0 && left > 0) {
                shot.fire(p);
                left--;
            }
            return left > 0;
        }
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/AircupressureGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AircupressureGameTests {
    private AircupressureGameTests() {}

    @GameTest(template = "empty")
    public static void aTapFiresABurstOfThreeBullets(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, -30f); // aimed up: nothing in the way
        BenderState s = freshAirState(MasteryTier.ADEPT, Aircupressure.ID);
        cast(p, s, Aircupressure.ID, 0f);
        helper.assertTrue(constructsOf(helper, p, AirProjectileConstruct.class).size() == 1, "the first flick at once");
        tickChannels(p, s, 4);
        helper.assertTrue(constructsOf(helper, p, AirProjectileConstruct.class).size() == 3, "three in a burst");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBulletStaggersWhatItHits(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 6));
        cast(p, freshAirState(MasteryTier.ADEPT, Aircupressure.ID), Aircupressure.ID, 0f);
        helper.succeedWhen(() -> helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "pressure-point stagger"));
    }

    @GameTest(template = "empty")
    public static void theCatchSwallowsARivalsBulletAndRefundsChi(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer rival = caster(helper, 3, 1, 10, 180f, 0f);
        AirProjectileConstruct incoming = AirProjectileConstruct.launch(rival, new ResourceLocation("avatarbending", "aircupressure"),
                p.getEyePosition().add(0, 0, 2), AirProjectileConstruct.Params.builder(new Vec3(0, 0, -1)).speed(0.1).range(8).build());
        BenderState s = freshAirState(MasteryTier.ADEPT, Aircupressure.ID);
        float before = s.chi().get();
        cast(p, s, Aircupressure.CATCH, 0f);
        helper.assertFalse(incoming.isAlive(), "caught");
        helper.assertTrue(s.chi().get() > before - 3f, "the caught air pays more than the catch cost (3 spent, 4 back)");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`aTapFiresABurstOfThreeBullets` <- in `BurstChannel.tick`, delete `shot.fire(p);`;
`aBulletStaggersWhatItHits` <- in `Shot.fire`, delete `.offBalance(30)`;
`theCatchSwallowsARivalsBulletAndRefundsChi` <- delete the `refund` line.

- [ ] **Step 7: Commit** (`feat(air): Aircupressure - finger-flicked bursts and the canon catch`).

---

## Task 19: Air Scooter (spec ability 11) - and the invention-path hook

**Files:** `ability/air/AirScooter.java`; `AirScooterDefinitionTest`
(`assertFamily(AirScooter.ID, AirScooter.PASSENGER, AirScooter.WHEEL)` and R-BRACKET-TIER:
`assertEquals(MasteryTier.ADEPT, AirTuning.of(AirScooter.ID).tier())`); `AirAbilities` (+1);
`gametest/air/AirScooterGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.HitTracker;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Air spec ability 11, Air Scooter (master bracket; ADEPT per R-BRACKET-TIER). Canon: <i>air
 * scooter</i> (invented by Aang - the invention-path key, spec 4); <i>air wheel</i> (Tenzin's
 * modification). A MOVEMENT channel: PRIMARY rides a spinning sphere of air - fast, a high stride,
 * light on its feet; held still (charge >= 0.5 and not moving) it levitates in place for 5-10 s
 * (spec, R4B-HOLD, R4B-FLOAT). MODIFIER {@link #PASSENGER} carries the creature or player in front
 * (R4B-PASSENGER). SHIFT {@link #WHEEL}: the sphere spins around the bender and cuts through
 * {@code air_cuttable} blocks ahead (spec open item: a whitelist and a cap). While ridden it tells
 * the 4C master seat every 10 ticks (the invention path). Spiral (R4B-SPIRAL). Animation (no still):
 * mount by two hands circling at knee height and a hop; adults ride standing, a hand trailing,
 * counter-rotating against the spin.
 */
public final class AirScooter {
    public static final String ID = "avatarbending:air_scooter";
    public static final String PASSENGER = "avatarbending:air_scooter_passenger";
    public static final String WHEEL = "avatarbending:air_scooter_wheel";
    /** CONSTANTs. */
    public static final double SPEED_BONUS = 1.2;
    public static final double STRIDE = 1.0;
    public static final double RIDE_GRAVITY = 0.35;
    public static final float HOVER_AT = 0.5f;
    public static final int WHEEL_CUT_BUDGET = 24;

    private AirScooter() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> ride(c, null, false));
        AirAbilities.add(registry, animations, PASSENGER, c -> ride(c, Targeting.raycastEntity(c.player(), 4), false));
        AirAbilities.add(registry, animations, WHEEL, c -> ride(c, null, true));
    }

    static void ride(AirCast c, @Nullable Entity passenger, boolean wheel) {
        boolean hover = !wheel && passenger == null && c.charge() >= HOVER_AT
                && c.player().getDeltaMovement().horizontalDistance() < 0.05;
        VfxHandle vfx = c.ctx().vfx().startAnchored(wheel ? AirVfx.shell(1.2f, c.charge()) : AirVfx.column(0.6f, 0.4f, c.charge()));
        int ticks = hover ? 100 + Math.round(100f * c.charge()) : 200 + Math.round(200f * c.charge());
        c.startChannel(new ScooterChannel(hover, wheel, passenger == null ? null : passenger.getUUID(), vfx), ticks);
        c.cue(AirLinks.Phase.WINDUP);
        c.castPuff(c.player().position().add(0, 0.3, 0), new Vec3(0, 1, 0));
    }

    static final class ScooterChannel implements AirChannel {
        private final boolean hover;
        private final boolean wheel;
        @Nullable private UUID passenger;
        private final VfxHandle vfx;
        private final BlockEditBudget cuts = new BlockEditBudget(WHEEL_CUT_BUDGET);
        private final HitTracker bumped = new HitTracker();

        ScooterChannel(boolean hover, boolean wheel, @Nullable UUID passenger, VfxHandle vfx) {
            this.hover = hover;
            this.wheel = wheel;
            this.passenger = passenger;
            this.vfx = vfx;
        }

        @Override public Slot slot() { return Slot.MOVEMENT; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.speed(p, hover ? 0.0 : SPEED_BONUS);
            AirMotion.step(p, STRIDE);
            if (hover) {
                AirMotion.gravity(p, 0.0);
                AirMotion.grantFloat(p, FloatGrants.Reason.SCOOTER);
                Vec3 v = p.getDeltaMovement();
                AirMotion.velocity(p, new Vec3(v.x, 0, v.z));
            } else {
                AirMotion.gravity(p, RIDE_GRAVITY);
            }
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age % 10 == 0) AirLinks.scooterActive(p); // the invention path (4C)
            if (age % 30 == 1) AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.LOOP);
            if (passenger != null) carry(p);
            if (wheel) cutAhead(p, age);
            AirVfx.keepAlive(vfx, wheel ? AirVfx.shell(1.2f, 0.5f) : AirVfx.column(0.6f, 0.4f, 0.5f), age);
            return true;
        }

        private void carry(ServerPlayer p) {
            Entity e = p.serverLevel().getEntity(passenger);
            if (e == null || !e.isAlive() || e.distanceToSqr(p) > 36) {
                passenger = null;
                return;
            }
            Vec3 l = p.getLookAngle();
            Vec3 back = new Vec3(l.x, 0, l.z).lengthSqr() < 1e-6 ? Vec3.ZERO : new Vec3(l.x, 0, l.z).normalize().scale(-0.8);
            Vec3 seat = p.position().add(back);
            if (e instanceof ServerPlayer sp && sp.connection != null) sp.connection.teleport(seat.x, seat.y, seat.z, sp.getYRot(), sp.getXRot());
            else e.teleportTo(seat.x, seat.y, seat.z);
            e.resetFallDistance();
        }

        /** The air wheel: air_cuttable blocks in the sphere's path go (area sample of the body's box ahead). */
        private void cutAhead(ServerPlayer p, int age) {
            Vec3 l = p.getLookAngle();
            Vec3 ahead = new Vec3(l.x, 0, l.z).lengthSqr() < 1e-6 ? Vec3.ZERO : new Vec3(l.x, 0, l.z).normalize().scale(0.9);
            AABB box = p.getBoundingBox().move(ahead).inflate(0.2, 0, 0.2);
            if (!cuts.exhausted()) {
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY + 0.01, box.minZ),
                        BlockPos.containing(box.maxX, box.maxY - 0.01, box.maxZ))) {
                    AirWorldEdit.cut(p.serverLevel(), p, q.immutable(), Direction.UP, cuts);
                    if (cuts.exhausted()) break;
                }
            }
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive())) {
                if (bumped.tryHit(e.getUUID())) AirForce.push(p, e, AirForce.radial(p.position(), e.position(), 0.6, 0.2), AirLinks.Hit.SPIRAL);
            }
            if (age % 10 == 0) bumped.reset();
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            AirMotion.clearSpeedAndStep(p);
            AirMotion.clearGravity(p);
            AirMotion.revokeFloat(p, FloatGrants.Reason.SCOOTER);
            vfx.stop();
        }
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/AirScooterGameTests.java` (imports add `net.minecraftforge.common.ForgeMod`,
`net.minecraft.world.entity.ai.attributes.Attributes`, `net.minecraft.world.entity.item.ItemEntity`, `net.minecraft.world.phys.AABB`):

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirScooterGameTests {
    private AirScooterGameTests() {}

    @GameTest(template = "empty")
    public static void ridingIsFastHighStridedAndEndsOnAFreshSneak(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.ID, 0f);
        helper.assertTrue(AirMotion.modifierAmount(p, Attributes.MOVEMENT_SPEED, AirMotion.SPEED_ID) == AirScooter.SPEED_BONUS, "fast");
        helper.assertTrue(AirMotion.modifierAmount(p, ForgeMod.STEP_HEIGHT_ADDITION.get(), AirMotion.STEP_ID) == AirScooter.STRIDE, "rides up steps");
        p.setShiftKeyDown(true);
        tickChannels(p, s, 1);
        helper.assertTrue(AirMotion.modifierAmount(p, Attributes.MOVEMENT_SPEED, AirMotion.SPEED_ID) == 0.0, "a fresh sneak dismounts");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heldStillTheScooterLevitatesInPlace(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.ID, 1f);
        helper.assertTrue(Math.abs(p.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get())) < 1e-9, "weightless");
        helper.assertTrue(p.getAbilities().mayfly, "exempt from the floating kick (R4B-FLOAT)");
        tickChannels(p, s, 201);
        helper.assertFalse(p.getAbilities().mayfly, "5-10 s, then down (spec)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thePassengerIsCarriedBehindTheRider(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 2, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 4));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.PASSENGER, 0f);
        p.moveTo(p.getX() + 3, p.getY(), p.getZ() + 4);
        tickChannels(p, s, 1);
        helper.assertTrue(husk.distanceTo(p) < 1.5, "the passenger rides along, distance " + husk.distanceTo(p));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theAirWheelCutsTimberAheadWithoutDrops(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(3, 2, 4), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(3, 1, 6), Blocks.IRON_BLOCK);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.WHEEL, 0f);
        tickChannels(p, s, 1);
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 4)).isAir() && helper.getBlockState(new BlockPos(3, 2, 4)).isAir(),
                "the wheel cuts through the trunk");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).isEmpty(), "no drops");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`ridingIsFastHighStridedAndEndsOnAFreshSneak` <- in `end`, delete `AirMotion.clearSpeedAndStep(p);`;
`heldStillTheScooterLevitatesInPlace` <- in `end`, delete `AirMotion.revokeFloat(...)`;
`thePassengerIsCarriedBehindTheRider` <- in `tick`, delete `if (passenger != null) carry(p);`;
`theAirWheelCutsTimberAheadWithoutDrops` <- in `cutAhead`, replace `AirWorldEdit.cut(...)` with nothing.

- [ ] **Step 7: Commit** (`feat(air): Air Scooter - ride, levitate in place, passenger, air wheel; invention hook`).

---

## Task 20: Air Spout (spec ability 12) and `CloudPlatformConstruct`

**Files:** `entity/air/CloudPlatformConstruct.java`; `AirAbilityEntities` (+`CLOUD_PLATFORM`); `AirConstructRenderers` (+1);
`ability/air/AirSpout.java`; `AirSpoutDefinitionTest` (`assertFamily(AirSpout.ID, AirSpout.LEVITATION, AirSpout.CLOUD)`);
`AirAbilities` (+1); `gametest/air/AirSpoutGameTests.java`; `en_us.json` (+`entity.avatarbending.cloud_platform`: "Cloud").

- [ ] **Step 1: Type** (in `AirAbilityEntities`):

```java
    /** {@code avatarbending:cloud_platform}: cloudbending's standable cloud (an entity, so no block edit). */
    public static final RegistryObject<EntityType<CloudPlatformConstruct>> CLOUD_PLATFORM =
            ENTITY_TYPES.register("cloud_platform", () ->
                    EntityType.Builder.<CloudPlatformConstruct>of(CloudPlatformConstruct::new, MobCategory.MISC)
                            .sized(3.0f, 0.5f).fireImmune().clientTrackingRange(6).updateInterval(20)
                            .build("cloud_platform"));
```

and the renderer line in `AirConstructRenderers`.

- [ ] **Step 2: `CloudPlatformConstruct`**

```java
package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cloudbending's platform (air spec ability 12, shift: "lay a cloud platform others can stand on").
 * A solid entity, like a boat: {@link #canBeCollidedWith()} is true, so players and mobs stand on it
 * (vanilla entity collision: EntityGetter.getEntityCollisions). It never edits a block and simply
 * dissolves when its life ends.
 */
public class CloudPlatformConstruct extends BendingConstruct {
    @Nullable private VfxHandle vfx;

    public CloudPlatformConstruct(EntityType<? extends CloudPlatformConstruct> type, Level level) { super(type, level); }

    public static CloudPlatformConstruct place(ServerPlayer owner, ResourceLocation abilityId, Vec3 bottomCentre, int lifeTicks) {
        return BendingConstruct.spawn(owner.serverLevel(), AirAbilityEntities.CLOUD_PLATFORM.get(), owner, abilityId,
                bottomCentre, lifeTicks);
    }

    @Override public boolean canBeCollidedWith() { return true; }

    @Override
    protected void constructTick() {
        if (vfx == null) vfx = vfx().startAnchored(AirVfx.column(1.4f, 0.4f, 1f));
        AirVfx.keepAlive(vfx, AirVfx.column(1.4f, 0.4f, 1f), tickCount);
    }

    @Override
    protected void onExpire() {
        if (vfx != null) vfx.stop();
    }
}
```

- [ ] **Step 3: test red, `AirSpout`, red "not registered", hook, green.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.core.air.bending.HoverMath;
import com.avatarbending.entity.air.CloudPlatformConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 12, Air Spout (master bracket; ADEPT per R-BRACKET-TIER). Canon: <i>air spout</i>;
 * <i>levitation</i>; <i>cloudbending / cloud manipulation</i>. PRIMARY rises on a rotating column to
 * 6-10 blocks above the ground and hovers there as long as it is maintained (a MOVEMENT channel;
 * R4B-FLOAT), the column's base blowing out fires and snow. MODIFIER {@link #LEVITATION}: a
 * cloud-like board underfoot, surfing through the air where the bender looks (server-driven
 * velocity every 2 ticks; may stutter under lag - labelled). SHIFT {@link #CLOUD}: lays a cloud
 * platform others can stand on for 30 s. Spiral (R4B-SPIRAL). Animation: AA-8 / spec spiral -
 * feet together, arms spiralling down past the hips, turning slowly on the column's axis.
 */
public final class AirSpout {
    public static final String ID = "avatarbending:air_spout";
    public static final String LEVITATION = "avatarbending:air_spout_levitation";
    public static final String CLOUD = "avatarbending:air_spout_cloud";
    /** CONSTANTs. */
    public static final float BASE_HEIGHT = 6f;
    public static final double BOARD_SPEED = 0.55;
    public static final int CLOUD_TICKS = 600;
    static final int EDIT_BUDGET = 16;

    private AirSpout() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirSpout::spout);
        AirAbilities.add(registry, animations, LEVITATION, AirSpout::board);
        AirAbilities.add(registry, animations, CLOUD, AirSpout::cloud);
    }

    static void spout(AirCast c) {
        double ground = groundY(c.player());
        double target = ground + c.range(BASE_HEIGHT + 4f * c.charge());
        VfxHandle vfx = c.ctx().vfx().startAnchored(AirVfx.column(0.8f, 2f, c.charge()));
        c.startChannel(new SpoutChannel(target, vfx), 200 + Math.round(400f * c.charge()));
        c.cue(AirLinks.Phase.WINDUP);
        c.castPuff(c.player().position(), new Vec3(0, 1, 0));
    }

    static void board(AirCast c) {
        VfxHandle vfx = c.ctx().vfx().startAnchored(AirVfx.column(1.0f, 0.3f, c.charge()));
        c.startChannel(new BoardChannel(vfx), 200 + Math.round(200f * c.charge()));
        c.castPuff(c.player().position(), new Vec3(0, -1, 0));
    }

    static void cloud(AirCast c) {
        Targeting.SurfacePick pick = Targeting.surfacePick(c.player(), 8);
        Vec3 at = pick != null
                ? new Vec3(pick.adjacent().getX() + 0.5, pick.adjacent().getY(), pick.adjacent().getZ() + 0.5)
                : c.eye().add(c.look().scale(4));
        CloudPlatformConstruct.place(c.player(), c.abilityId(), at, CLOUD_TICKS);
        c.cue(AirLinks.Phase.WINDUP);
        c.castPuff(c.hand(), c.look());
    }

    /** Y of the first solid ground below the feet (24 blocks), or the feet themselves. */
    static double groundY(ServerPlayer p) {
        Vec3 feet = p.position();
        BlockHitResult hit = p.level().clip(new ClipContext(feet, feet.add(0, -24, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
        return hit.getType() == HitResult.Type.MISS ? feet.y : hit.getLocation().y;
    }

    static final class SpoutChannel implements AirChannel {
        private final double targetY;
        private final VfxHandle vfx;
        private final BlockEditBudget edits = new BlockEditBudget(EDIT_BUDGET);

        SpoutChannel(double targetY, VfxHandle vfx) {
            this.targetY = targetY;
            this.vfx = vfx;
        }

        @Override public Slot slot() { return Slot.MOVEMENT; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.gravity(p, 0.0);
            AirMotion.grantFloat(p, FloatGrants.Reason.SPOUT);
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age % 2 == 1) AirMotion.velocity(p, new Vec3(0, HoverMath.verticalSpeed(p.getY(), targetY), 0));
            if (age % 10 == 0 && !edits.exhausted()) {
                BlockPos base = BlockPos.containing(p.getX(), groundY(p) + 0.01, p.getZ()); // the column's foot (area, not a ray seed)
                for (BlockPos q : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 0, 1))) {
                    AirWorldEdit.extinguish(p.serverLevel(), p, q.immutable(), Direction.UP, edits);
                    AirWorldEdit.scatterSnow(p.serverLevel(), p, q.immutable(), Direction.UP, edits);
                }
            }
            if (age % 30 == 1) AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.LOOP);
            AirVfx.keepAlive(vfx, AirVfx.column(0.8f, 2f, 0.5f), age);
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            AirMotion.clearGravity(p);
            AirMotion.revokeFloat(p, FloatGrants.Reason.SPOUT);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
            vfx.stop();
        }
    }

    static final class BoardChannel implements AirChannel {
        private final VfxHandle vfx;

        BoardChannel(VfxHandle vfx) { this.vfx = vfx; }

        @Override public Slot slot() { return Slot.MOVEMENT; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.gravity(p, 0.0);
            AirMotion.grantFloat(p, FloatGrants.Reason.BOARD);
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age % 2 == 1) {
                Vec3 l = p.getLookAngle();
                AirMotion.velocity(p, new Vec3(l.x * BOARD_SPEED, Math.max(-0.3, Math.min(0.3, l.y * 0.35)), l.z * BOARD_SPEED));
            }
            if (age % 30 == 1) AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.LOOP);
            AirVfx.keepAlive(vfx, AirVfx.column(1.0f, 0.3f, 0.5f), age);
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            AirMotion.clearGravity(p);
            AirMotion.revokeFloat(p, FloatGrants.Reason.BOARD);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
            vfx.stop();
        }
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/AirSpoutGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirSpoutGameTests {
    private AirSpoutGameTests() {}

    @GameTest(template = "empty")
    public static void theSpoutRisesThenHoversAndLandsSoftly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirSpout.ID);
        cast(p, s, AirSpout.ID, 0f);
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y > 0.2, "rising on the column");
        helper.assertTrue(p.getAbilities().mayfly, "float exemption (R4B-FLOAT)");
        p.moveTo(p.getX(), p.getY() + AirSpout.BASE_HEIGHT, p.getZ()); // at the column's height
        tickChannels(p, s, 2);
        helper.assertTrue(Math.abs(p.getDeltaMovement().y) < 0.05, "hovering, vy " + p.getDeltaMovement().y);
        p.setShiftKeyDown(true);
        tickChannels(p, s, 1);
        helper.assertFalse(p.getAbilities().mayfly, "ended");
        helper.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "a soft way down");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCloudBoardSurfsWhereTheBenderLooks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirSpout.ID);
        cast(p, s, AirSpout.LEVITATION, 0f);
        tickChannels(p, s, 1);
        helper.assertTrue(Math.abs(p.getDeltaMovement().z - AirSpout.BOARD_SPEED) < 1e-6, "surfing +Z");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCloudPlatformHoldsUpAHusk(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f); // looking level into empty air: a mid-air cloud 4 ahead
        cast(p, freshAirState(MasteryTier.ADEPT, AirSpout.ID), AirSpout.CLOUD, 0f);
        CloudPlatformConstruct cloud = constructsOf(helper, p, CloudPlatformConstruct.class).get(0);
        double top = cloud.getBoundingBox().maxY;
        Husk h = EntityType.HUSK.create(helper.getLevel());
        h.moveTo(cloud.getX(), top + 0.2, cloud.getZ());
        h.removeFreeWill();
        helper.getLevel().addFreshEntity(h);
        helper.runAtTickTime(helper.getTick() + 20, () -> {
            helper.assertTrue(h.getY() >= top - 0.05, "the husk stands on the cloud, y " + h.getY() + " top " + top);
            helper.succeed();
        });
    }
}
```

(`Husk` is `net.minecraft.world.entity.monster.Husk`; `Mob.removeFreeWill()` is public - javap
verified. The husk is spawned by hand, not by `spawnWithNoFreeWill`, because that helper takes a
block position relative to the test and the cloud's top is mid-air.)

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`theSpoutRisesThenHoversAndLandsSoftly` <- in `SpoutChannel.end`, delete the SLOW_FALLING line;
`theCloudBoardSurfsWhereTheBenderLooks` <- use `BOARD_SPEED * 0` in `BoardChannel.tick`;
`aCloudPlatformHoldsUpAHusk` <- in `CloudPlatformConstruct`, delete the `canBeCollidedWith` override.

- [ ] **Step 7: Commit** (`feat(air): Air Spout - column hover, cloud board, standable cloud`).

- [ ] **Batch D review** after this task.

---
## Task 21: Tornado (spec ability 13) and `AirVortexConstruct`

**Files:** `entity/air/AirVortexConstruct.java`; `AirAbilityEntities` (+`AIR_VORTEX`); `AirConstructRenderers` (+1);
`ability/air/Tornado.java`; `TornadoDefinitionTest` (`assertFamily(Tornado.ID, Tornado.RIDE, Tornado.MERGE)` and the
pure `assertEquals(1f, Tornado.mergeScale(0)); assertEquals(2f, Tornado.mergeScale(2)); assertTrue(Tornado.mergeScale(10) <= Tornado.MAX_MERGE_SCALE)`);
`AirAbilities` (+1); `gametest/air/TornadoGameTests.java`; `en_us.json` (+`entity.avatarbending.air_vortex`: "Tornado").

- [ ] **Step 1: Type** (in `AirAbilityEntities`):

```java
    /** {@code avatarbending:air_vortex}: a travelling tornado or a static air vortex. */
    public static final RegistryObject<EntityType<AirVortexConstruct>> AIR_VORTEX =
            ENTITY_TYPES.register("air_vortex", () ->
                    EntityType.Builder.<AirVortexConstruct>of(AirVortexConstruct::new, MobCategory.MISC)
                            .sized(1.0f, 2.0f).fireImmune().clientTrackingRange(6).updateInterval(2)
                            .build("air_vortex"));
```

plus its renderer line.

- [ ] **Step 2: `AirVortexConstruct`**

```java
package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirForce;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.PushMath;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tornado (air spec ability 13): a server-side column of spinning air. TRAVELLING - the ranged
 * tornado peeling off a mid-air kick, gliding along the ground (climbs one block, follows the ground
 * down, stops at a wall), lifting and spinning what it meets. STATIC - the held air vortex: traps
 * what is inside on a ring, disorients the living, throws projectiles outward. DEVIATION
 * (R4B-VORTEX-SOUNDPROOF): the canon vortex also soundproofs its interior; not implemented. The
 * base puts out fires and scatters snow (R-WORLD). Spiral (R4B-SPIRAL).
 */
public class AirVortexConstruct extends BendingConstruct {
    public enum Mode { TRAVELLING, STATIC }

    private Mode mode = Mode.TRAVELLING;
    private Vec3 heading = Vec3.ZERO;
    private double speed;
    private float radius = 1.6f;
    private float height = 4f;
    private float power;
    @Nullable private VfxHandle vfx;
    private final BlockEditBudget edits = new BlockEditBudget(24);

    public AirVortexConstruct(EntityType<? extends AirVortexConstruct> type, Level level) { super(type, level); }

    public static AirVortexConstruct spawn(ServerPlayer owner, ResourceLocation abilityId, Vec3 base, Mode mode, Vec3 heading,
                                           double speed, float radius, float height, int lifeTicks, float power) {
        return BendingConstruct.spawn(owner.serverLevel(), AirAbilityEntities.AIR_VORTEX.get(), owner, abilityId, base, lifeTicks, e -> {
            e.mode = mode;
            e.heading = heading.lengthSqr() > 1e-6 ? new Vec3(heading.x, 0, heading.z).normalize() : Vec3.ZERO;
            e.speed = Math.max(0, Math.min(1.5, speed));
            e.radius = Math.max(0.5f, Math.min(8f, radius));
            e.height = Math.max(1f, Math.min(16f, height));
            e.power = power;
        });
    }

    public Mode mode() { return mode; }
    public float radius() { return radius; }
    public float height() { return height; }

    @Override
    protected void constructTick() {
        if (!(level() instanceof ServerLevel level)) return;
        if (vfx == null) vfx = vfx().startAnchored(AirVfx.column(radius, height, power));
        if (mode == Mode.TRAVELLING && speed > 0) travel(level);
        ServerPlayer owner = owner();
        Vec3 base = position();
        AABB box = new AABB(base.x - radius, base.y, base.z - radius, base.x + radius, base.y + height, base.z + radius);
        for (Entity e : level.getEntities(this, box, e -> e.isAlive() && !e.isSpectator() && !(e instanceof BendingConstruct) && !isOwner(e))) {
            Vec3 at = e.position();
            if (Math.hypot(at.x - base.x, at.z - base.z) > radius) continue;
            if (e instanceof Projectile) {
                AirForce.deflect(owner, e, new Vec3(base.x, at.y, base.z));
                continue;
            }
            double lift = mode == Mode.STATIC ? (at.y < base.y + height * 0.6 ? 0.08 : -0.02) : (at.y < base.y + height ? 0.12 : 0.0);
            TargetingMath.Vec swirl = PushMath.swirl(new TargetingMath.Vec(base.x, base.y, base.z), new TargetingMath.Vec(at.x, at.y, at.z),
                    mode == Mode.STATIC ? 0.25 : 0.35, radius * 0.6, mode == Mode.STATIC ? 0.12 : 0.05, lift);
            // A vortex SETS motion (half the old, plus the swirl) so nothing is accelerated without bound.
            Vec3 target = e.getDeltaMovement().scale(0.5).add(swirl.x(), swirl.y(), swirl.z());
            AirForce.push(owner, e, target.subtract(e.getDeltaMovement()), AirLinks.Hit.SPIRAL);
            if (mode == Mode.STATIC && e instanceof LivingEntity l && tickCount % 20 == 0) {
                l.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0)); // traps and disorients (spec)
            }
        }
        if (owner != null && tickCount % 10 == 0 && !edits.exhausted()) {
            BlockPos foot = BlockPos.containing(base.x, base.y + 0.01, base.z); // the column's foot (area, not a ray seed)
            for (BlockPos q : BlockPos.betweenClosed(foot.offset(-1, 0, -1), foot.offset(1, 0, 1))) {
                AirWorldEdit.extinguish(level, owner, q.immutable(), Direction.UP, edits);
                AirWorldEdit.scatterSnow(level, owner, q.immutable(), Direction.UP, edits);
            }
        }
        if (tickCount % 30 == 1) {
            ResourceLocation id = abilityId();
            if (id != null) AirLinks.cueFor(level, base, AirLinks.familyOf(id.toString()), AirLinks.Phase.LOOP);
        }
        AirVfx.keepAlive(vfx, AirVfx.column(radius, height, power), tickCount);
    }

    /** Glide along the ground: climb one block, follow the ground down, stop at a wall. */
    private void travel(ServerLevel level) {
        Vec3 next = position().add(heading.scale(speed));
        BlockPos feet = BlockPos.containing(next.x, next.y + 0.01, next.z);
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
            BlockPos up = feet.above();
            if (!level.getBlockState(up).getCollisionShape(level, up).isEmpty()) return;
            next = next.add(0, 1, 0);
        } else {
            BlockPos below = feet.below();
            if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) next = next.add(0, -0.5, 0);
        }
        setPos(next);
    }

    @Override
    protected void onExpire() {
        if (vfx != null) vfx.stop();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Mode", mode.name());
        tag.putDouble("HX", heading.x);
        tag.putDouble("HZ", heading.z);
        tag.putDouble("Speed", speed);
        tag.putFloat("Radius", radius);
        tag.putFloat("Height", height);
        tag.putFloat("Power", power);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        try {
            mode = Mode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException e) {
            mode = Mode.STATIC;
        }
        Vec3 h = new Vec3(tag.getDouble("HX"), 0, tag.getDouble("HZ"));
        heading = Double.isFinite(h.lengthSqr()) && h.lengthSqr() > 1e-6 ? h.normalize() : Vec3.ZERO;
        speed = Math.max(0, Math.min(1.5, tag.getDouble("Speed")));
        radius = Math.max(0.5f, Math.min(8f, tag.getFloat("Radius")));
        height = Math.max(1f, Math.min(16f, tag.getFloat("Height")));
        power = tag.getFloat("Power");
        vfx = null;
    }
}
```

- [ ] **Step 3: test red, `Tornado`, red "not registered", hook, green.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.entity.air.AirVortexConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 13, Tornado (master bracket; ADEPT per R-BRACKET-TIER). Canon: <i>air vortex</i>;
 * <i>tornado</i>; <i>hurricanes</i>. PRIMARY tap: a mid-air kick summons a ranged tornado (Aang
 * against Combustion Man at the Western Air Temple) - from the ground the cast hops first, because
 * the canon kick is thrown from a jump. Held (charge >= {@link #VORTEX_AT}): a large static air
 * vortex where the bender looks that traps, disorients and throws projectiles out (R4B-HOLD).
 * MODIFIER {@link #RIDE}: encircle yourself and ride it - fast travel that climbs near-vertical
 * faces (Aang escaping Ozai at Wulong Forest). SHIFT {@link #MERGE}: with other airbenders within
 * {@link #MERGE_RADIUS} blocks, one far larger tornado (R4B-MERGE). Animation: AA-2, the airborne
 * roundhouse; the ride is a tight standing spin.
 */
public final class Tornado {
    public static final String ID = "avatarbending:tornado";
    public static final String RIDE = "avatarbending:tornado_ride";
    public static final String MERGE = "avatarbending:tornado_merge";
    /** CONSTANTs. */
    public static final float VORTEX_AT = 0.6f;
    public static final double TRAVEL_SPEED = 0.35;
    public static final float TRAVEL_RANGE = 20f;
    public static final float TAP_RADIUS = 1.6f;
    public static final double MERGE_RADIUS = 8;
    public static final float MAX_MERGE_SCALE = 3f;
    public static final double RIDE_SPEED = 0.9;

    private Tornado() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, Tornado::tornado);
        AirAbilities.add(registry, animations, RIDE, Tornado::ride);
        AirAbilities.add(registry, animations, MERGE, Tornado::merge);
    }

    /** Size factor of a merged tornado with {@code others} other airbenders nearby. Pure. */
    public static float mergeScale(int others) { return Math.min(MAX_MERGE_SCALE, 1f + 0.5f * Math.max(0, others)); }

    static void tornado(AirCast c) {
        if (c.charge() >= VORTEX_AT) {
            Vec3 at = ground(c.player(), Targeting.lookPoint(c.player(), c.range(12f)));
            AirVortexConstruct.spawn(c.player(), c.abilityId(), at, AirVortexConstruct.Mode.STATIC, Vec3.ZERO, 0,
                    c.radius(3f + 1.5f * c.charge()), 5f, 120 + Math.round(80f * c.charge()), c.charge());
        } else {
            kick(c, 1f, 1f);
        }
        c.cue(AirLinks.Phase.WINDUP);
        c.castPuff(c.foot(), c.horizontalLook());
    }

    static void kick(AirCast c, float scale, float lifeScale) {
        ServerPlayer p = c.player();
        if (p.onGround()) {
            Vec3 v = p.getDeltaMovement();
            AirMotion.velocity(p, new Vec3(v.x, 0.42, v.z)); // canon: the kick is thrown from the air
        }
        Vec3 dir = c.horizontalLook();
        int life = Math.round(lifeScale * (float) Math.ceil(c.range(TRAVEL_RANGE) / TRAVEL_SPEED));
        AirVortexConstruct.spawn(p, c.abilityId(), p.position().add(dir.scale(2)), AirVortexConstruct.Mode.TRAVELLING, dir,
                TRAVEL_SPEED, c.radius(TAP_RADIUS) * scale, 4f * scale, life, c.charge());
    }

    static void ride(AirCast c) {
        VfxHandle vfx = c.ctx().vfx().startAnchored(AirVfx.column(1.2f, 2.5f, c.charge()));
        c.startChannel(new RideChannel(vfx), 80 + Math.round(80f * c.charge()));
        c.castPuff(c.player().position(), new Vec3(0, 1, 0));
    }

    static void merge(AirCast c) {
        int others = otherAirbendersNear(c.player(), MERGE_RADIUS);
        kick(c, mergeScale(others), others > 0 ? 1.5f : 1f);
        c.cue(AirLinks.Phase.WINDUP);
        c.castPuff(c.foot(), c.horizontalLook());
    }

    static int otherAirbendersNear(ServerPlayer p, double r) {
        return p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(r),
                o -> o != p && BenderData.of(o).resolve().map(d -> d.state().getElement() == Element.AIR).orElse(false)).size();
    }

    /** The ground under a look point (a down ray from it, 8 blocks), else the point itself. */
    static Vec3 ground(ServerPlayer p, Vec3 point) {
        BlockHitResult hit = p.level().clip(new ClipContext(point, point.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? point : hit.getLocation();
    }

    static final class RideChannel implements AirChannel {
        private final VfxHandle vfx;

        RideChannel(VfxHandle vfx) { this.vfx = vfx; }

        @Override public Slot slot() { return Slot.MOVEMENT; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.gravity(p, 0.0);
            AirMotion.grantFloat(p, FloatGrants.Reason.TORNADO_RIDE);
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age % 2 == 1) {
                Vec3 l = p.getLookAngle();
                Vec3 h = new Vec3(l.x, 0, l.z).lengthSqr() < 1e-6 ? Vec3.ZERO : new Vec3(l.x, 0, l.z).normalize();
                double vy = p.horizontalCollision ? 0.6 : Math.max(-0.3, Math.min(0.3, l.y * 0.4)); // ascends near-vertical faces
                AirMotion.velocity(p, new Vec3(h.x * RIDE_SPEED, vy, h.z * RIDE_SPEED));
            }
            if (age % 5 == 0) {
                for (LivingEntity e : Targeting.sphere(p.serverLevel(), p.position(), 1.8, p)) {
                    AirForce.push(p, e, AirForce.radial(p.position(), e.position(), 0.5, 0.2), AirLinks.Hit.SPIRAL);
                }
            }
            if (age % 30 == 1) AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.LOOP);
            AirVfx.keepAlive(vfx, AirVfx.column(1.2f, 2.5f, 0.5f), age);
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            AirMotion.clearGravity(p);
            AirMotion.revokeFloat(p, FloatGrants.Reason.TORNADO_RIDE);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
            vfx.stop();
        }
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/TornadoGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class TornadoGameTests {
    private TornadoGameTests() {}

    @GameTest(template = "empty")
    public static void aTapKicksOffATravellingTornadoThatLiftsWhatItMeets(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 1, 6));
        double y0 = husk.getY();
        cast(p, freshAirState(MasteryTier.ADEPT, Tornado.ID), Tornado.ID, 0f);
        AirVortexConstruct v = constructsOf(helper, p, AirVortexConstruct.class).get(0);
        helper.assertTrue(v.mode() == AirVortexConstruct.Mode.TRAVELLING, "a ranged tornado");
        helper.assertTrue(p.getDeltaMovement().y > 0.3, "the kick is thrown from a jump (AA-2)");
        helper.succeedWhen(() -> helper.assertTrue(husk.getY() > y0 + 0.5, "lifted by the tornado"));
    }

    @GameTest(template = "empty")
    public static void aHeldCastIsAStaticVortexThatTrapsAndDisorients(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 20f);
        cast(p, freshAirState(MasteryTier.ADEPT, Tornado.ID), Tornado.ID, 1f);
        AirVortexConstruct v = constructsOf(helper, p, AirVortexConstruct.class).get(0);
        helper.assertTrue(v.mode() == AirVortexConstruct.Mode.STATIC, "a held air vortex");
        Husk h = EntityType.HUSK.create(helper.getLevel());
        h.moveTo(v.getX() + 1, v.getY(), v.getZ());
        h.removeFreeWill();
        helper.getLevel().addFreshEntity(h);
        helper.runAtTickTime(helper.getTick() + 30, () -> {
            helper.assertTrue(h.hasEffect(MobEffects.CONFUSION), "disoriented");
            helper.assertTrue(Math.hypot(h.getX() - v.getX(), h.getZ() - v.getZ()) <= v.radius() + 0.5, "trapped inside");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theRideCarriesTheBenderAndClimbsFaces(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, Tornado.ID);
        cast(p, s, Tornado.RIDE, 0f);
        tickChannels(p, s, 1);
        helper.assertTrue(Math.abs(p.getDeltaMovement().z - Tornado.RIDE_SPEED) < 1e-6, "riding where the bender looks");
        p.horizontalCollision = true;
        tickChannels(p, s, 2);
        helper.assertTrue(p.getDeltaMovement().y == 0.6, "ascends a near-vertical face");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSoloHurricaneIsAnOrdinaryTornado(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 1, 0f, 0f);
        cast(p, freshAirState(MasteryTier.ADEPT, Tornado.ID), Tornado.MERGE, 0f);
        AirVortexConstruct v = constructsOf(helper, p, AirVortexConstruct.class).get(0);
        helper.assertTrue(Math.abs(v.radius() - Tornado.TAP_RADIUS) < 1e-4, "no other airbender: no merge (R4B-MERGE)");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`aTapKicksOffATravellingTornadoThatLiftsWhatItMeets` <- in `AirVortexConstruct.constructTick`, set `lift` to 0 for TRAVELLING;
`aHeldCastIsAStaticVortexThatTrapsAndDisorients` <- delete the CONFUSION line;
`theRideCarriesTheBenderAndClimbsFaces` <- replace `p.horizontalCollision ? 0.6 :` with `false ? 0.6 :`;
`aSoloHurricaneIsAnOrdinaryTornado` <- `mergeScale` returns `1.5f + ...`.

- [ ] **Step 7: Commit** (`feat(air): Tornado - mid-air kick tornado, static vortex, ride, merged hurricane`).

---

## Task 22: Air Blades (spec ability 14)

**Files:** `ability/air/AirBlades.java`; `AirBladesDefinitionTest` (`assertFamily(AirBlades.ID, AirBlades.STAFF, null)`);
`AirAbilities` (+1); `gametest/air/AirBladesGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;

/**
 * Air spec ability 14, Air Blades (master bracket; ADEPT per R-BRACKET-TIER). Canon: <i>air blades</i>
 * - a focused slicing current that cuts stone or timber. PRIMARY: a thin blade that cuts the first
 * {@code air_cuttable} block it meets; charged, it cuts through up to 1 + 4 x charge blocks in a line
 * and shears plants. MODIFIER {@link #STAFF}: the canon-preferred form - with an airbender staff or
 * mechanist's glider in hand (4A focus) the narrow profile makes a long piercing crescent that cuts a
 * three-wide row; without one it is the ordinary blade (R4B-STAFF-FALLBACK). Animation (no still):
 * short, hard, stopped motions - a knife-hand from a high guard dropping on a diagonal, the hips a
 * beat late; with the staff a two-handed reaping arc, the shaft edge-on.
 */
public final class AirBlades {
    public static final String ID = "avatarbending:air_blades";
    public static final String STAFF = "avatarbending:air_blades_staff";

    private AirBlades() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> launch(c, false));
        AirAbilities.add(registry, animations, STAFF, c -> launch(c, AirLinks.holdsStaff(c.player())));
    }

    static void launch(AirCast c, boolean staffForm) {
        float p = c.charge();
        AirProjectileConstruct.launch(c.player(), c.abilityId(), c.hand(),
                AirProjectileConstruct.Params.builder(c.look())
                        .speed(2.2).range(c.range(16f)).hitRadius(0.2f).size(staffForm ? 1.2f : 0.35f, 0.1f)
                        .damage(c.damage(5f + 2f * p)).knockback(0.3f, 0.05f).pierce(staffForm)
                        .cuts(true).shears(true).editBudget(1 + Math.round(4f * p) + (staffForm ? 2 : 0))
                        .hit(AirLinks.Hit.GUST).shape(AirProjectileConstruct.Shape.BLADE).power(p).build());
        if (staffForm) c.ctx().vfx().play(AirVfx.crescent(c.hand().add(c.look()), c.look(), 1.2f, p));
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(c.hand(), c.look());
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/AirBladesGameTests.java` (imports add `com.avatarbending.registry.AirItems`,
`net.minecraft.world.InteractionHand`, `net.minecraft.world.item.ItemStack`):

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirBladesGameTests {
    private AirBladesGameTests() {}

    private static void logs(GameTestHelper h, int x) {
        for (int z = 4; z <= 6; z++) h.setBlock(new BlockPos(x, 2, z), Blocks.OAK_LOG);
    }

    @GameTest(template = "empty")
    public static void aTapCutsOneLogAndAFullChargeCutsThrough(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        logs(helper, 3);
        logs(helper, 11);
        ServerPlayer tap = caster(helper, 3, 1, 1, 0f, 0f);
        ServerPlayer full = caster(helper, 11, 1, 1, 0f, 0f);
        cast(tap, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.ID, 0f);
        cast(full, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.ID, 1f);
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 4)).isAir(), "the tap cuts the first log");
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 5)).is(Blocks.OAK_LOG), "...and only the first");
            for (int z = 4; z <= 6; z++) helper.assertTrue(helper.getBlockState(new BlockPos(11, 2, z)).isAir(), "charged: cuts through");
        });
    }

    @GameTest(template = "empty")
    public static void theStaffCrescentCutsAThreeWideRow(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 2; x <= 4; x++) helper.setBlock(new BlockPos(x, 2, 5), Blocks.OAK_PLANKS);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AirItems.AIRBENDER_STAFF.get()));
        cast(p, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.STAFF, 0f);
        helper.succeedWhen(() -> {
            for (int x = 2; x <= 4; x++) helper.assertTrue(helper.getBlockState(new BlockPos(x, 2, 5)).isAir(), "three wide at x=" + x);
        });
    }

    @GameTest(template = "empty")
    public static void withoutAStaffTheStaffFormIsTheOrdinaryBlade(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, -40f);
        cast(p, freshAirState(MasteryTier.ADEPT, AirBlades.ID), AirBlades.STAFF, 0f);
        AirProjectileConstruct blade = constructsOf(helper, p, AirProjectileConstruct.class).get(0);
        helper.assertTrue(blade.params().halfWidth() < 0.5f && !blade.params().pierce(), "R4B-STAFF-FALLBACK");
        helper.succeed();
    }
}
```

(`AirItems.AIRBENDER_STAFF` - 4A Task 11, D9; a fresh staff stack is closed, which is the focus state.)

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`aTapCutsOneLogAndAFullChargeCutsThrough` <- `.editBudget(1)` regardless of charge;
`theStaffCrescentCutsAThreeWideRow` <- in `AirProjectileConstruct.passThrough`, delete the neighbour-cut loop;
`withoutAStaffTheStaffFormIsTheOrdinaryBlade` <- register STAFF as `c -> launch(c, true)`.

- [ ] **Step 7: Commit** (`feat(air): Air Blades - cutting blade and the staff crescent`).

---

## Task 23: Concussive Wake (spec ability 15) - laps are the charge

**Files:** `ability/air/ConcussiveWake.java`; `ConcussiveWakeDefinitionTest`
(`assertFamily(ConcussiveWake.ID, ConcussiveWake.WIDE, null)` and `assertEquals(ConcussiveWake.ID, AirChannels.LAP_FAMILY)`);
`AirAbilities` (+1); `gametest/air/ConcussiveWakeGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.WakePower;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 15, Concussive Wake (master bracket; ADEPT per R-BRACKET-TIER). Canon:
 * <i>concussive wake</i> (Aang against Zuko in the Crystal Catacombs). The charge IS the martial
 * art: hold BEND and run in a circle - every lap walked during the hold (AirChannels' LapCounter,
 * one pulse cue per lap) strengthens the wake, 3 laps is full (ruling R4B-LAPS). Release: a
 * highly compressed blast shaped like the user's body (1 wide x 2 tall), piercing, straight down
 * the tangent. MODIFIER {@link #WIDE}: shorter and wider. Animation: pose reference 4.2 - Bagua
 * circle walking (AA-12 footwork), torso turned toward the centre, palms up; release a full stop
 * and a double-palm thrust.
 */
public final class ConcussiveWake {
    public static final String ID = "avatarbending:concussive_wake";
    public static final String WIDE = "avatarbending:concussive_wake_wide";

    private ConcussiveWake() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> fire(c, false));
        AirAbilities.add(registry, animations, WIDE, c -> fire(c, true));
    }

    static void fire(AirCast c, boolean wide) {
        float power = WakePower.of(AirChannels.consumeLaps(c.player()));
        Vec3 dir = c.horizontalLook();
        Vec3 origin = c.player().position().add(0, 1.0, 0).add(dir.scale(0.6));
        AirProjectileConstruct.Params.Builder b = AirProjectileConstruct.Params.builder(dir)
                .speed(1.4).hitRadius(0.3f).pierce(true).gusts(true).editBudget(16)
                .hit(AirLinks.Hit.GUST).shape(AirProjectileConstruct.Shape.WAKE).power(power);
        if (wide) {
            b.size(2.0f, 0.8f).range(c.range(6f + 4f * power)).damage(c.damage(2f + 4f * power)).knockback(1.2f + 1.2f * power, 0.25f);
        } else {
            b.size(0.5f, 1.0f).range(c.range(10f + 10f * power)).damage(c.damage(3f + 6f * power)).knockback(1.0f + 1.5f * power, 0.25f);
        }
        AirProjectileConstruct.launch(c.player(), c.abilityId(), origin, b.build());
        c.cue(AirLinks.Phase.RELEASE);
        c.castPuff(origin, dir);
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/ConcussiveWakeGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class ConcussiveWakeGameTests {
    private ConcussiveWakeGameTests() {}

    @GameTest(template = "empty")
    public static void lapsWalkedDuringTheHoldMakeTheWakeStronger(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer still = caster(helper, 3, 1, 1, 0f, -30f);
        cast(still, freshAirState(MasteryTier.ADEPT, ConcussiveWake.ID), ConcussiveWake.ID, 1f);
        float weak = constructsOf(helper, still, AirProjectileConstruct.class).get(0).params().damage();

        ServerPlayer walker = caster(helper, 11, 1, 6, 0f, -30f);
        BenderState s = freshAirState(MasteryTier.ADEPT, ConcussiveWake.ID);
        s.stampChargeStart(ConcussiveWake.ID, walker.server.getTickCount());
        double cx = walker.getX(), cz = walker.getZ();
        for (int i = 0; i <= 125; i++) { // three Baguazhang laps of radius 2
            double a = 2 * Math.PI * i / 40.0;
            walker.moveTo(cx + 2 * Math.cos(a), walker.getY(), cz + 2 * Math.sin(a));
            AirChannels.tickPlayer(walker, s);
        }
        walker.moveTo(cx, walker.getY(), cz);
        cast(walker, s, ConcussiveWake.ID, 1f);
        float strong = constructsOf(helper, walker, AirProjectileConstruct.class).get(0).params().damage();
        helper.assertTrue(strong > weak + 3f, "three laps make a far stronger wake (" + weak + " vs " + strong + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theBodyShapedWakeHitsEveryoneInItsPath(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity a = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 4));
        LivingEntity b = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 7));
        float ha = a.getHealth(), hb = b.getHealth();
        cast(p, freshAirState(MasteryTier.ADEPT, ConcussiveWake.ID), ConcussiveWake.ID, 0f);
        helper.succeedWhen(() -> helper.assertTrue(a.getHealth() < ha && b.getHealth() < hb, "piercing: both struck"));
    }
}
```

- [ ] **Step 5: Lang.** **Step 6: sabotage lines:**
`lapsWalkedDuringTheHoldMakeTheWakeStronger` <- in `fire`, use `WakePower.of(0)`;
`theBodyShapedWakeHitsEveryoneInItsPath` <- `.pierce(false)`.

- [ ] **Step 7: Commit** (`feat(air): Concussive Wake - laps walked in the hold power a body-shaped blast`).

- [ ] **Batch E review** after this task.

---

## Task 24: Spiritual Projection (spec ability 16) - the spirit, its camera, the body's vulnerability

**Files:** `entity/air/SpiritProjectionConstruct.java`; `AirAbilityEntities` (+`SPIRIT_PROJECTION`);
`AirConstructRenderers` (+1); `client/air/SpiritCameraHandler.java`; `ability/air/SpiritualProjection.java`;
`ability/air/AirGuard.java` (+1 line); `SpiritualProjectionDefinitionTest` (`assertFamily(SpiritualProjection.ID, SpiritualProjection.SEEK, null)`);
`AirAbilities` (+1); `gametest/air/SpiritualProjectionGameTests.java`; `en_us.json` (+`entity.avatarbending.spirit_projection`: "Projected Spirit").

- [ ] **Step 1: Type** (in `AirAbilityEntities`):

```java
    /** {@code avatarbending:spirit_projection}: the projected spirit (no physics; its owner is synced for the camera). */
    public static final RegistryObject<EntityType<SpiritProjectionConstruct>> SPIRIT_PROJECTION =
            ENTITY_TYPES.register("spirit_projection", () ->
                    EntityType.Builder.<SpiritProjectionConstruct>of(SpiritProjectionConstruct::new, MobCategory.MISC)
                            .sized(0.4f, 0.4f).fireImmune().clientTrackingRange(8).updateInterval(1)
                            .build("spirit_projection"));
```

plus its renderer line.

- [ ] **Step 2: `SpiritProjectionConstruct`**

```java
package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.core.air.bending.ProjectionMath;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * The projected spirit (air spec ability 16; Jinora under Lake Laogai). Passes through solid matter
 * ({@code noPhysics}, positions set directly), drifting where its owner looks - or, seeking, toward
 * a bonded creature - never more than {@link #LEASH} blocks from the body. Its owner's UUID is
 * synced so the owner's client can look through it (client.air.SpiritCameraHandler; ruling
 * R4B-PROJECTION). Never saved: a reloaded world has no projection to resume.
 */
public class SpiritProjectionConstruct extends BendingConstruct {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(SpiritProjectionConstruct.class, EntityDataSerializers.OPTIONAL_UUID);
    /** CONSTANTs. */
    public static final double SPEED = 0.3;
    public static final double SEEK_SPEED = 0.5;
    public static final double LEASH = 48;

    private Vec3 anchor = Vec3.ZERO;
    @Nullable private UUID seek;
    @Nullable private VfxHandle vfx;

    public SpiritProjectionConstruct(EntityType<? extends SpiritProjectionConstruct> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER, Optional.empty());
    }

    public static SpiritProjectionConstruct spawn(ServerPlayer owner, ResourceLocation abilityId, int lifeTicks, @Nullable UUID seek) {
        return BendingConstruct.spawn(owner.serverLevel(), AirAbilityEntities.SPIRIT_PROJECTION.get(), owner, abilityId,
                owner.getEyePosition(), lifeTicks, e -> {
                    e.anchor = owner.position();
                    e.seek = seek;
                    e.entityData.set(OWNER, Optional.of(owner.getUUID()));
                });
    }

    /** Works on both sides (synced): whose spirit this is. */
    public boolean isProjectionOf(UUID player) { return entityData.get(OWNER).map(player::equals).orElse(false); }

    @Override
    protected void constructTick() {
        ServerPlayer owner = owner();
        if (owner == null || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        if (vfx == null) vfx = vfx().startAnchored(AirVfx.shell(0.4f, 1f));
        Vec3 next;
        Entity target = seek != null ? level.getEntity(seek) : null;
        if (target != null && target.isAlive()) {
            Vec3 goal = target.position().add(0, target.getBbHeight() + 1, 0);
            Vec3 to = goal.subtract(position());
            next = to.length() < 1.5 ? position() : position().add(to.normalize().scale(SEEK_SPEED));
        } else {
            next = position().add(owner.getLookAngle().scale(SPEED));
        }
        TargetingMath.Vec held = ProjectionMath.leash(new TargetingMath.Vec(anchor.x, anchor.y, anchor.z),
                new TargetingMath.Vec(next.x, next.y, next.z), LEASH);
        setPos(held.x(), held.y(), held.z());
        AirVfx.keepAlive(vfx, AirVfx.shell(0.4f, 1f), tickCount);
    }

    @Override
    protected void onExpire() {
        if (vfx != null) vfx.stop();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (vfx != null) vfx.stop();
        super.remove(reason);
    }

    @Override public boolean shouldBeSaved() { return false; }
}
```

(`Entity.remove(RemovalReason)` is public and not final in 1.20.1 - javap verified; `discard()` is
final and calls it.)

- [ ] **Step 3: The client camera** - `src/main/java/com/avatarbending/client/air/SpiritCameraHandler.java`:

```java
package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.SpiritProjectionConstruct;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Spiritual projection's view (ruling R4B-PROJECTION). Client only. While the local player's spirit
 * exists, the camera rides it; the body stays where it is, because LocalPlayer ignores movement
 * input whenever it is not the camera entity (mouse look still turns it, which steers the spirit on
 * the server). When the spirit is gone the camera returns. Never touches a camera some other code set.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class SpiritCameraHandler {
    private SpiritCameraHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        SpiritProjectionConstruct mine = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof SpiritProjectionConstruct s && s.isProjectionOf(mc.player.getUUID())) {
                mine = s;
                break;
            }
        }
        Entity camera = mc.getCameraEntity();
        if (mine != null && camera != mine) mc.setCameraEntity(mine);
        else if (mine == null && camera instanceof SpiritProjectionConstruct) mc.setCameraEntity(mc.player);
    }
}
```

- [ ] **Step 4: test red, `SpiritualProjection`, red "not registered", hook, green.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.entity.air.SpiritProjectionConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Air spec ability 16, Spiritual Projection (master bracket; ADEPT per R-BRACKET-TIER). Canon:
 * <i>spiritual projection</i> (Mangal, Jinora). PRIMARY: meditate - the spirit leaves the body and
 * passes through solid matter to scout (a SPIRIT channel, 10-30 s). MODIFIER {@link #SEEK}: the
 * spirit seeks someone the bender shares a strong bond with - a teammate or the bender's own tamed
 * animal (R4B-BOND; the bonded bison is R-BISON). Release (a new BEND press), the end of the hold,
 * or any blow to the body snaps the spirit back: "the body stays vulnerable - the roster's one hard
 * commitment". Sound: near-silence, a low room tone. Animation: AA-10 / AA-11 seated meditation, and
 * then no motion at all.
 */
public final class SpiritualProjection {
    public static final String ID = "avatarbending:spiritual_projection";
    public static final String SEEK = "avatarbending:spiritual_projection_seek";
    /** CONSTANT. */
    public static final float SEEK_RADIUS = 64f;

    private SpiritualProjection() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> project(c, null));
        AirAbilities.add(registry, animations, SEEK, c -> project(c, nearestBond(c.player(), c.range(SEEK_RADIUS))));
    }

    static void project(AirCast c, @Nullable Entity bond) {
        int ticks = 200 + Math.round(400f * c.charge());
        SpiritProjectionConstruct spirit = SpiritProjectionConstruct.spawn(c.player(), c.abilityId(), ticks + 20,
                bond == null ? null : bond.getUUID());
        c.startChannel(new ProjectionChannel(spirit), ticks);
        c.cue(AirLinks.Phase.LOOP);
        c.castPuff(c.eye(), new Vec3(0, 1, 0));
    }

    /** A teammate (vanilla scoreboard team) or a tamed animal the bender owns, nearest first. */
    @Nullable
    public static LivingEntity nearestBond(ServerPlayer p, double r) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r),
                        e -> e != p && e.isAlive() && (p.isAlliedTo(e) || (e instanceof TamableAnimal t && t.isOwnedBy(p))))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
    }

    /** AirGuard calls this whenever the bender is hurt: the struck body pulls the spirit home. */
    public static void onBodyHurt(ServerPlayer p) {
        AirChannels.find(p, ProjectionChannel.class).ifPresent(ch -> ch.struck = true);
    }

    static final class ProjectionChannel implements AirChannel {
        private final SpiritProjectionConstruct spirit;
        boolean struck;

        ProjectionChannel(SpiritProjectionConstruct spirit) { this.spirit = spirit; }

        @Override public Slot slot() { return Slot.SPIRIT; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (struck || !spirit.isAlive()) return false;
            if (age % 60 == 1) AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.LOOP);
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            spirit.discard();
            AirLinks.cueFor(p.level(), p.position(), ID, AirLinks.Phase.RELEASE); // the snap back
        }
    }
}
```

In `AirGuard.adjust`, add as the first statement:

```java
        SpiritualProjection.onBodyHurt(p); // spec 16: the body stays vulnerable; a blow ends the projection
```

- [ ] **Step 5: GameTests** `gametest/air/SpiritualProjectionGameTests.java` (imports add
`net.minecraft.world.entity.animal.Wolf`, `com.avatarbending.ability.air.AirGuard`, `com.avatarbending.entity.air.SpiritProjectionConstruct`):

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpiritualProjectionGameTests {
    private SpiritualProjectionGameTests() {}

    @GameTest(template = "empty")
    public static void theSpiritPassesThroughAWallWhileTheBodyStays(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 1; x <= 5; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 2, 0f, 0f);
        Vec3 body = p.position();
        BenderState s = freshAirState(MasteryTier.ADEPT, SpiritualProjection.ID);
        cast(p, s, SpiritualProjection.ID, 0f);
        SpiritProjectionConstruct spirit = constructsOf(helper, p, SpiritProjectionConstruct.class).get(0);
        helper.assertTrue(spirit.isProjectionOf(p.getUUID()), "the owner is synced for the camera");
        double wallFar = helper.absolutePos(new BlockPos(3, 1, 6)).getZ();
        helper.succeedWhen(() -> {
            helper.assertTrue(spirit.getZ() > wallFar, "the spirit is beyond the wall, z " + spirit.getZ());
            helper.assertTrue(p.position().equals(body), "the body never moved");
        });
    }

    @GameTest(template = "empty")
    public static void aBlowToTheBodySnapsTheSpiritBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 2, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 4));
        BenderState s = freshAirState(MasteryTier.ADEPT, SpiritualProjection.ID);
        cast(p, s, SpiritualProjection.ID, 0f);
        SpiritProjectionConstruct spirit = constructsOf(helper, p, SpiritProjectionConstruct.class).get(0);
        AirGuard.adjust(p, helper.getLevel().damageSources().mobAttack(husk), 1f);
        tickChannels(p, s, 1);
        helper.assertFalse(spirit.isAlive(), "the vulnerable body pulled the spirit home");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seekingDriftsTowardTheBendersOwnTamedAnimal(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 2, 0f, 0f);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(12, 1, 9));
        wolf.tame(p);
        cast(p, freshAirState(MasteryTier.ADEPT, SpiritualProjection.ID), SpiritualProjection.SEEK, 0f);
        SpiritProjectionConstruct spirit = constructsOf(helper, p, SpiritProjectionConstruct.class).get(0);
        double d0 = spirit.distanceTo(wolf);
        helper.succeedWhen(() -> helper.assertTrue(spirit.distanceTo(wolf) < d0 - 3, "seeking the bond (R4B-BOND)"));
    }

    @GameTest(template = "empty")
    public static void aNewPressEndsTheProjection(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 2, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, SpiritualProjection.ID);
        cast(p, s, SpiritualProjection.ID, 0f);
        SpiritProjectionConstruct spirit = constructsOf(helper, p, SpiritProjectionConstruct.class).get(0);
        s.stampChargeStart(SpiritualProjection.ID, p.server.getTickCount() + 1);
        tickChannels(p, s, 1);
        helper.assertFalse(spirit.isAlive(), "release: snap back");
        helper.succeed();
    }
}
```

- [ ] **Step 6: Lang.** **Step 7: sabotage lines:**
`theSpiritPassesThroughAWallWhileTheBodyStays` <- in the constructor, delete `this.noPhysics = true;` AND
replace `setPos(held...)` with `moveByDelta(new Vec3(held.x(), held.y(), held.z()).subtract(position()))` (collides with the wall);
`aBlowToTheBodySnapsTheSpiritBack` <- delete the `SpiritualProjection.onBodyHurt(p);` line in `AirGuard`;
`seekingDriftsTowardTheBendersOwnTamedAnimal` <- in `nearestBond`, drop the `TamableAnimal` clause;
`aNewPressEndsTheProjection` <- in `ProjectionChannel.end`, delete `spirit.discard();`.

- [ ] **Step 8: Commit** (`feat(air): Spiritual Projection - no-physics spirit, client camera, seek, vulnerable body`).

---

## Task 25: Yangchen's suffocation (spec open item, ruled R-SUFFOCATE) - non-lethal only

**Files:** `ability/air/YangchenSuffocation.java`; `YangchenSuffocationDefinitionTest`
(`assertFamily(YangchenSuffocation.ID, null, null)`, `assertEquals(MasteryTier.MASTER, AirTuning.of(YangchenSuffocation.ID).tier())`,
and a source scan: the class file must not mention `hurt(`, `setAirSupply`, `kill(` or `setHealth` -
read `src/main/java/com/avatarbending/ability/air/YangchenSuffocation.java` as text and assert none
of those strings occur); `AirAbilities` (+1); `gametest/air/YangchenSuffocationGameTests.java`; `en_us.json`.

- [ ] **Step 1-3.**

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * Yangchen's suffocation (air spec section 10 open item; ruling R-SUFFOCATE, R4B-YANGCHEN). Canon:
 * Avatar Yangchen knew the suffocation technique and deliberately used it only to cause
 * unconsciousness or dizziness, true to her pacifist principles. MASTER only (taught to the anointed,
 * 4C MasterBrackets.YANGCHEN). A ball of air held around the target's head (a STREAM channel) dazes
 * it - nausea, slowness, weakness; a mob also loses its path and its target. It NEVER damages and
 * never touches the air supply (an emptied air supply drowns under water). Every cast costs heavy
 * attachment (+{@link #ATTACHMENT_COST}): the single most culturally forbidden thing an airbender
 * can do, even done gently. The lethal version and the vacuum are not implemented. Animation: no
 * canon pose; a Baguazhang palm cupping and slowly closing [I].
 */
public final class YangchenSuffocation {
    public static final String ID = "avatarbending:yangchen_suffocation";
    /** CONSTANTs. */
    public static final float ATTACHMENT_COST = 15f;
    public static final float RANGE = 12f;
    public static final double HOLD_RANGE = 14;

    private YangchenSuffocation() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, YangchenSuffocation::hold);
    }

    static void hold(AirCast c) {
        AirLinks.addAttachment(c.player(), ATTACHMENT_COST);
        LivingEntity target = Targeting.raycastEntity(c.player(), c.range(RANGE));
        if (target != null) c.startChannel(new HoldChannel(target, c.ctx().vfx()), 40 + Math.round(60f * c.charge()));
        c.cue(target != null ? AirLinks.Phase.RELEASE : AirLinks.Phase.WINDUP);
        c.castPuff(c.hand(), c.look());
    }

    /** Dizziness and stupor - never harm. */
    public static void daze(LivingEntity t) {
        t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, t instanceof Player ? 3 : 6));
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
        if (t instanceof Mob m) {
            m.getNavigation().stop();
            m.setTarget(null);
        }
    }

    static final class HoldChannel implements AirChannel {
        private final LivingEntity target;
        private final VfxEmitter vfx;

        HoldChannel(LivingEntity target, VfxEmitter vfx) {
            this.target = target;
            this.vfx = vfx;
        }

        @Override public Slot slot() { return Slot.STREAM; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (!target.isAlive() || target.distanceTo(p) > HOLD_RANGE || !p.hasLineOfSight(target)) return false;
            if (age % 20 == 1) {
                daze(target);
                AirLinks.onHitLiving(p, target);
                vfx.play(AirVfx.headSphere(target.getEyePosition()));
            }
            return true;
        }
    }
}
```

- [ ] **Step 4: GameTests** `gametest/air/YangchenSuffocationGameTests.java`:

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class YangchenSuffocationGameTests {
    private YangchenSuffocationGameTests() {}

    @GameTest(template = "empty")
    public static void itDazesButNeverHarmsEvenAOneHeartTarget(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 5));
        husk.setHealth(1f);
        BenderState s = freshAirState(MasteryTier.MASTER, YangchenSuffocation.ID);
        float before = AirLinks.attachment(p);
        helper.assertTrue(cast(p, s, YangchenSuffocation.ID, 1f), "a master may use it");
        tickChannels(p, s, 100);
        helper.assertTrue(husk.isAlive() && husk.getHealth() == 1f, "R-SUFFOCATE: never kills, no damage at all");
        helper.assertTrue(husk.hasEffect(MobEffects.CONFUSION) && husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "dazed");
        helper.assertFalse(husk.hasEffect(MobEffects.POISON) || husk.hasEffect(MobEffects.WITHER) || husk.hasEffect(MobEffects.HARM), "no harmful effect");
        helper.assertTrue(AirLinks.attachment(p) >= before + YangchenSuffocation.ATTACHMENT_COST - 1e-3f, "heavy attachment cost");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyTheAnointedMayUseIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 1, 0f, 0f);
        helper.assertFalse(cast(p, freshAirState(MasteryTier.ADEPT, YangchenSuffocation.ID), YangchenSuffocation.ID, 0f), "MASTER only");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Lang** - `"ability.avatarbending.yangchen_suffocation": "Yangchen's Suffocation"`.
**Step 6: sabotage lines:**
`itDazesButNeverHarmsEvenAOneHeartTarget` <- add `t.hurt(t.damageSources().magic(), 1f);` to `daze` (also turns the source-scan JUnit red);
`onlyTheAnointedMayUseIt` <- set the roster tier to ADEPT.

- [ ] **Step 7: Commit** (`feat(air): Yangchen's suffocation - master-only, non-lethal daze, heavy attachment cost`).

---

## Task 26: Unassisted flight (R-FLIGHT) and the glide / flight poses (R-ANIM hand-off from 4A)

**Files:** replace `ability/air/AirFlight.java` (Task 6 stub); `AirAbilities` (+`AirFlight.registerPoses(animations);` as the
LAST line); `test/.../AirFlightDefinitionTest.java`; `gametest/air/AirFlightGameTests.java`.

- [ ] **Step 1: Definition test** -

```java
class AirFlightDefinitionTest {
    @Test
    void theGlideAndFlightPosesAreBoundButAreNotAbilities() {
        com.avatarbending.ability.Abilities.bootstrap();
        assertTrue(com.avatarbending.ability.Abilities.ANIMATIONS.clipFor(AirClips.GLIDE_POSE,
                com.avatarbending.primitive.AnimationPhase.LOOP).isPresent(), "glide pose bound (R4B-POSES)");
        assertTrue(com.avatarbending.ability.Abilities.ANIMATIONS.clipFor(AirClips.FLIGHT_POSE,
                com.avatarbending.primitive.AnimationPhase.LOOP).isPresent(), "flight pose bound");
        assertTrue(com.avatarbending.ability.Abilities.REGISTRY.get(AirClips.FLIGHT_POSE).isEmpty(),
                "R-FLIGHT: flight is never a scroll ability");
    }
}
```

Run red (`registerPoses` missing).

- [ ] **Step 2: `AirFlight`**

```java
package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Unassisted flight (air spec section 10; ruling R-FLIGHT, R4B-FLIGHT): the highest level of
 * airbending, achieved by Guru Laghima and Zaheer by severing the last earthly tether. Never on a
 * scroll: while 4A's zero-attachment predicate holds (no valuable carried or stored, no kill in the
 * window, all thirty-six tiers), the airbender may fly - vanilla's own {@code mayfly}. The instant a
 * valuable is picked up it switches off. DEVIATION in degree (canon: near-unattainable; here: very
 * hard), as R-FLIGHT records. Also drives two poses no ability owns (ruling R4B-POSES): 4A's glider
 * flight (the hanging pose, spec 3) and unassisted flight (AA-9, Zaheer hovering).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirFlight {
    private static final Set<UUID> GLIDE_SHOWN = new HashSet<>();
    private static final Set<UUID> FLIGHT_SHOWN = new HashSet<>();

    private AirFlight() {}

    static void registerPoses(AnimationBinding animations) {
        animations.register(AirClips.GLIDE_POSE, AirClips.of(AirClips.GLIDE_POSE), 0f);
        animations.register(AirClips.FLIGHT_POSE, AirClips.of(AirClips.FLIGHT_POSE), 0f);
    }

    /** Every tick for an airbender (AirChannels.tickPlayer). */
    static void tick(ServerPlayer p) {
        if (p.tickCount % 20 == 0) evaluate(p);
        poses(p);
    }

    /** Grants or revokes flight now. @return whether the airbender may fly. */
    public static boolean evaluate(ServerPlayer p) {
        boolean free = AirLinks.canFlyUnassisted(p);
        if (free) AirMotion.grantFloat(p, FloatGrants.Reason.FLIGHT);
        else AirMotion.revokeFloat(p, FloatGrants.Reason.FLIGHT);
        return free;
    }

    /** "The instant the player picks up something valuable, it switches off." */
    @SubscribeEvent
    public static void onPickup(PlayerEvent.ItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && AirMotion.hasFloat(p, FloatGrants.Reason.FLIGHT)) evaluate(p);
    }

    /** LOOP on entering a pose state, RECOVER on leaving it, so every viewer sees it. */
    public static void poses(ServerPlayer p) {
        transition(p, GLIDE_SHOWN, AirLinks.isGliding(p), AirClips.GLIDE_POSE);
        transition(p, FLIGHT_SHOWN, AirMotion.hasFloat(p, FloatGrants.Reason.FLIGHT) && p.getAbilities().flying, AirClips.FLIGHT_POSE);
    }

    public static boolean isShowing(ServerPlayer p, String pose) {
        return (AirClips.GLIDE_POSE.equals(pose) ? GLIDE_SHOWN : FLIGHT_SHOWN).contains(p.getUUID());
    }

    private static void transition(ServerPlayer p, Set<UUID> shown, boolean now, String pose) {
        boolean was = shown.contains(p.getUUID());
        if (now && !was) {
            shown.add(p.getUUID());
            AnimationSync.broadcastPhase(p, pose, AnimationPhase.LOOP);
        } else if (!now && was) {
            shown.remove(p.getUUID());
            AnimationSync.broadcastPhase(p, pose, AnimationPhase.RECOVER);
        }
    }
}
```

Append `AirFlight.registerPoses(animations);` as the last line of `AirAbilities.bootstrap`. Run green.

- [ ] **Step 3: GameTests** `gametest/air/AirFlightGameTests.java` (imports add `com.avatarbending.core.air.AirData`,
`com.avatarbending.ability.air.AirFlight`, `com.avatarbending.core.air.bending.AirLinks`,
`net.minecraft.world.item.Items`, `net.minecraft.world.item.ItemStack`):

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirFlightGameTests {
    private AirFlightGameTests() {}

    @GameTest(template = "empty")
    public static void aTetherlessMasterMayFlyUntilAValuableIsPickedUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        var air = AirData.of(p).resolve().orElseThrow().state();
        air.setClearedTierCount(36);                       // all thirty-six tiers (4A AirState)
        air.setAttachment(0f);                             // never killed: secondsSinceLastKill starts at the cap
        helper.assertTrue(AirFlight.evaluate(p), "zero attachment in every canon sense");
        helper.assertTrue(p.getAbilities().mayfly, "unassisted flight");
        p.getInventory().add(new ItemStack(Items.DIAMOND)); // a valuable (4A air_valuables)
        helper.assertFalse(AirFlight.evaluate(p), "the last earthly tether");
        helper.assertFalse(p.getAbilities().mayfly, "flight switches off at once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thirtyFiveTiersIsNotEnough(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        AirData.of(p).resolve().orElseThrow().state().setClearedTierCount(35); // Aang passed thirty-five
        helper.assertFalse(AirFlight.evaluate(p), "R-FLIGHT needs all thirty-six");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void glidingShowsTheHangingPoseAndLandingClearsIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        var air = AirData.of(p).resolve().orElseThrow().state();
        air.setGliding(true);
        AirFlight.poses(p);
        helper.assertTrue(AirFlight.isShowing(p, AirClips.GLIDE_POSE), "LOOP broadcast on take-off");
        air.setGliding(false);
        AirFlight.poses(p);
        helper.assertFalse(AirFlight.isShowing(p, AirClips.GLIDE_POSE), "RECOVER on landing");
        helper.succeed();
    }
}
```

(4A ledger note: R-FLIGHT's "no valuables stored" uses 4A's container scan around the player; the
empty GameTest volume has none. `AirClips` is in `ability/air`; import it.)

- [ ] **Step 4: Build; sabotage lines:**
`aTetherlessMasterMayFlyUntilAValuableIsPickedUp` <- in `evaluate`, delete the `else AirMotion.revokeFloat(...)` branch;
`thirtyFiveTiersIsNotEnough` <- in `AirLinks.canFlyUnassisted`, replace the predicate with `true`;
`glidingShowsTheHangingPoseAndLandingClearsIt` <- in `transition`, delete `shown.remove(...)`.

- [ ] **Step 5: Commit** (`feat(air): unassisted flight at zero attachment; glide and flight poses`).

- [ ] **Batch F review** after this task.

---
## Task 27: Integration - roster, lang, temple hooks, the one GameTest batch

**Files:**
- Create: `src/test/java/com/avatarbending/ability/air/AirRosterTest.java`
- Modify: `src/main/java/com/avatarbending/gametest/air/AirAbilityTestSupport.java` (+`capabilityAirState`)
- Create: `src/main/java/com/avatarbending/gametest/air/AirTempleIntegrationGameTests.java`

- [ ] **Step 1: Master.** `git log --oneline HEAD..master`; merge if it moved; build; ledger.

- [ ] **Step 2: The roster test** (JUnit; reads 4C's pure `AirCueTable` and `MasterBrackets`):

```java
package com.avatarbending.ability.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.sound.AirCueTable;
import com.avatarbending.core.air.temple.MasterBrackets;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 4B Task 27: the whole air roster against the spec, 4C's brackets and cues, and the lang file. */
class AirRosterTest {
    private static final Path LANG = Path.of("src/main/resources/assets/avatarbending/lang/en_us.json");

    @Test
    void exactlyTheFortyThreeRosterIdsAreRegisteredAsAir() {
        Abilities.bootstrap();
        Set<String> registered = new HashSet<>();
        for (Ability a : Abilities.REGISTRY.forElement(Element.AIR)) registered.add(a.id());
        Set<String> roster = new HashSet<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) roster.add(e.id());
        assertEquals(roster, registered, "no air ability outside the roster, none of the roster missing");
        assertEquals(17, Abilities.REGISTRY.familyRoots(Element.AIR).size());
    }

    @Test
    void every4CCuePathIsARegisteredRoot() {
        Abilities.bootstrap();
        List<String> roots = new ArrayList<>();
        for (Ability a : Abilities.REGISTRY.familyRoots(Element.AIR)) roots.add(a.translationKey());
        assertEquals(new HashSet<>(AirCueTable.ABILITY_PATHS), new HashSet<>(roots), "4C's cue table names the same 17 families");
    }

    @Test
    void theMasterBracketsAreCastableBeforeTheAnointing() {
        Abilities.bootstrap();
        for (String id : MasterBrackets.ORDER) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError("4C teaches unregistered " + id));
            assertEquals(MasteryTier.ADEPT, a.requiredTier(), id + " (R-BRACKET-TIER)");
            assertEquals(AbilityVariant.PRIMARY, a.variant());
        }
        assertEquals(MasteryTier.MASTER, Abilities.REGISTRY.get(MasterBrackets.YANGCHEN).orElseThrow().requiredTier(), "R-SUFFOCATE");
    }

    @Test
    void everyIdHasANameAndThe4BLangBlockIsContiguous() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
        Set<String> mine = new HashSet<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            String key = "ability.avatarbending." + e.path();
            assertTrue(lang.has(key), "missing lang " + key);
            assertEquals(e.name(), lang.get(key).getAsString(), key);
            mine.add(key);
        }
        for (String entity : List.of("air_projectile", "air_funnel", "cloud_platform", "air_vortex", "spirit_projection")) {
            assertTrue(lang.has("entity.avatarbending." + entity), entity);
            mine.add("entity.avatarbending." + entity);
        }
        for (String k : List.of("death.attack.avatarbending.air_bending", "death.attack.avatarbending.air_bending.player",
                "death.attack.avatarbending.air_bending.item", "message.avatarbending.air.misfire")) {
            assertTrue(lang.has(k), k);
            mine.add(k);
        }
        List<String> keys = new ArrayList<>(lang.keySet());
        int first = -1, last = -1;
        for (int i = 0; i < keys.size(); i++) if (mine.contains(keys.get(i))) { if (first < 0) first = i; last = i; }
        for (int i = first; i <= last; i++) {
            assertTrue(mine.contains(keys.get(i)), "R-REGISTRIES: the 4B lang block must be contiguous, found " + keys.get(i));
        }
    }
}
```

Run: `python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew test --tests "com.avatarbending.ability.air.AirRosterTest" --console=plain` -> PASS.
Prove it can fail: (a) comment out `AirBlades.register(...)` in `AirAbilities` -> `exactlyTheFortyThreeRosterIdsAreRegisteredAsAir` and `theMasterBracketsAreCastableBeforeTheAnointing` FAIL; (b) move one 4B lang line above `"key.categories.avatarbending"` -> `everyIdHasANameAndThe4BLangBlockIsContiguous` FAILS. Restore.

- [ ] **Step 3: Capability-backed air players** (4C's hooks read the player's own `BenderData` through
`AirAccess`, and refuse with `displayClientMessage`, so these tests need a networked player whose
CAPABILITY state is the air state). Append to `AirAbilityTestSupport`:

```java
    /** A networked player standing at (x,y,z) facing yaw/pitch whose OWN BenderData is an AIR bender (for 4C hooks). */
    public static ServerPlayer networkedAirCaster(GameTestHelper helper, int x, int y, int z, float yaw, float pitch) {
        ServerPlayer p = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
        p.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, pitch);
        return p;
    }

    /** Configures {@code player}'s capability state like {@link #freshAirState} and returns it. */
    public static BenderState capabilityAirState(ServerPlayer player, MasteryTier tier, String... families) {
        BenderState s = com.avatarbending.core.BenderData.of(player).resolve().orElseThrow().state();
        BenderState fresh = freshAirState(tier, families);
        s.forceElement(Element.AIR);
        s.setTier(MasteryTier.MASTER);
        for (String id : fresh.getLearned()) s.learn(id, Element.AIR, MasteryTier.NOVICE);
        if (!fresh.getEquipped().isEmpty()) s.equip(fresh.getEquipped());
        s.setTier(tier);
        return s;
    }
```

- [ ] **Step 4: Temple integration GameTests** `gametest/air/AirTempleIntegrationGameTests.java`
(4C names: `AirBlocks.AIR_DOOR_LOCK`, `AirBlocks.MASTER_SEAT`, `AirEntities.AIRBALL`,
`AirDoorLockBlockEntity.charge()`, `AirTempleData.get(server).isInventor(UUID)` - D11/D12; use the
ledgered names if 4C drifted):

```java
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirTempleIntegrationGameTests {
    private AirTempleIntegrationGameTests() {}

    private static float lockCharge(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getBlockEntity(h.absolutePos(rel)) instanceof AirDoorLockBlockEntity be ? be.charge() : -1f;
    }

    @GameTest(template = "empty")
    public static void theSustainedPushDrivesThePipeLock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 5), AirBlocks.AIR_DOOR_LOCK.get());
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = capabilityAirState(p, MasteryTier.NOVICE, AirBlast.ID);
        cast(p, s, AirBlast.PUSH, 1f);
        tickChannels(p, s, 40);
        helper.assertTrue(lockCharge(helper, new BlockPos(3, 2, 5)) > 0f, "spec 5: a sustained Air Blast drives the pipes");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPassingGustDoesNotDriveThePipeLock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 5), AirBlocks.AIR_DOOR_LOCK.get());
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 1, 0f, 0f);
        cast(p, capabilityAirState(p, MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 0f);
        helper.runAtTickTime(helper.getTick() + 20, () -> {
            helper.assertTrue(lockCharge(helper, new BlockPos(3, 2, 5)) == 0f, "only SUSTAINED air opens it (R4B-SPIRAL)");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void anAirBlastPushesTheAirball(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 1, 0f, 0f);
        Entity ball = helper.spawn(AirEntities.AIRBALL.get(), new BlockPos(3, 2, 5));
        double z0 = ball.getZ();
        cast(p, capabilityAirState(p, MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 0f);
        helper.succeedWhen(() -> helper.assertTrue(ball.getZ() > z0 + 0.3, "the 4C airball took the hit"));
    }

    @GameTest(template = "empty")
    public static void ridingTheScooterBeforeTheMasterSeatIsTheInventionPath(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(6, 1, 6), AirBlocks.MASTER_SEAT.get());
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = capabilityAirState(p, MasteryTier.ADEPT, AirScooter.ID);
        com.avatarbending.core.air.AirData.of(p).resolve().orElseThrow().state().setClearedTierCount(30);
        cast(p, s, AirScooter.ID, 0f);
        tickChannels(p, s, 10);
        helper.assertTrue(AirTempleData.get(helper.getLevel().getServer()).isInventor(p.getUUID()),
                "spec 4 stage 2: performing the air scooter for the master is the invention path");
        helper.succeed();
    }
}
```

- [ ] **Step 5: Build and the green GameTest batch** (the ONE batch phase; ruling R4B-GT-ONCE):

```bash
cd /c/Users/alonl/avatar_wt/phase-4-air
python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew build --console=plain
python C:/Users/alonl/.avatar-tools/heavy.py P4 -- bash ./gradlew runGameTestServer --console=plain 2>&1 | tee build/air-gametest-green.log
```

Expected: every GameTest passes (pre-4B count + the 4B tests from Tasks 3, 5-7, 9-26 and this task;
record both numbers). A failure is fixed in the task that owns the test, then this step re-runs.
A dependency jar suddenly missing = shared-cache contention: re-run.

- [ ] **Step 6: Fail-first, in two sabotage runs** (every GameTest must be able to fail):
- **Run S1 - local sabotages:** apply every sabotage line recorded by Tasks 9-26 whose edit is in a
  family class (`ability/air/<Family>.java`) or a family-owned construct (`AirFunnelConstruct`,
  `CloudPlatformConstruct`, `AirVortexConstruct`, `SpiritProjectionConstruct`). Run
  `runGameTestServer` (`tee build/air-gametest-s1.log`). Every named test must be red.
- **Run S2 - engine sabotages:** restore (`git checkout -- <those files>`), then apply the sabotage
  lines whose edit is in shared 4B machinery (`AirWorldEdit`, `AirProjectileConstruct`, `AirChannels`,
  `AirMotion`, `AirTechnique`, `AirForce`, `AirGuard`, `AirLinks`, `FireWorldEdit`, `BenderCapability`)
  and this task's integration sabotages: in `AirBlast.PushChannel.tick` pass `AirLinks.Hit.GUST` to
  `templeBlock` (`theSustainedPushDrivesThePipeLock`); in `AirLinks.templeBlock` map every kind to
  `SUSTAINED` (`aPassingGustDoesNotDriveThePipeLock`); in `AirForce.push` delete the `templeEntity`
  line and push the airball as an ordinary entity with zero impulse (`anAirBlastPushesTheAirball`);
  in `AirScooter.ScooterChannel.tick` delete the `scooterActive` line
  (`ridingTheScooterBeforeTheMasterSeatIsTheInventionPath`). Run (`tee build/air-gametest-s2.log`).
  Every named test must be red.
- Restore everything with `git checkout -- <each sabotaged file>` (no stash), re-run the green batch
  once more, and confirm the green count equals Step 5's. Record per test: the sabotage, red in S1/S2,
  green after. A test that is red only because of a different sabotage in the same run is re-checked
  alone in a follow-up run and ledgered.

- [ ] **Step 7: Client start-up log check (no GUI interaction)** - follow the controller's runClient
procedure (1D ruling R-I): start the client, let it reach the title screen, stop it, and grep
`run/logs/latest.log` for `ERROR` lines mentioning `avatarbending:air_` (the client's
`ClipResolutionCheck` logs every missing clip at error, `ClientVfxHandler` every bad sprite id).
Expected: none. Ledger the result. If no runClient procedure is available, skip and ledger
"unverified: client start-up".

- [ ] **Step 8: Commit**

```bash
git add src/test/java/com/avatarbending/ability/air/AirRosterTest.java src/main/java/com/avatarbending/gametest/air/AirAbilityTestSupport.java src/main/java/com/avatarbending/gametest/air/AirTempleIntegrationGameTests.java
git commit -m "test(air): roster, lang and temple-hook integration; GameTest batch green with fail-first runs

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

Ledger: GameTest counts (green / S1 red / S2 red / green), runClient result, any deferred minor.

---

## Task 28: Whole-branch review (opus) and close-out

- [ ] **Step 1:** `git log --oneline HEAD..master` - merge if moved; build; re-run the green GameTest batch.
- [ ] **Step 2:** Dispatch ONE `opus` reviewer over `git diff <Task 0 base>..HEAD` with this plan,
`CONTROLLER_RULES.md`, the air spec, the pose reference and the ledger. Checklist:
  1. Purity: the File Structure's pure classes import no `net.minecraft`/`net.minecraftforge`; `ClientBoundaryTest` green; `client/air` is the only client code.
  2. Server authority: no new packet; every effect in `execute`, a channel tick or a construct tick.
  3. Every block edit goes through `AirWorldEdit` -> `FireWorldEdit.place/breakBlock`; ray seeds use the hit face; every `BlockPos.containing` is a commented area/path sample; per-cast budgets exist everywhere (grep `AirWorldEdit.` call sites).
  4. Sounds only through `AirLinks.cueFor` -> 4C `AirSounds.play` (grep `SoundEvents` / `playSound` under `ability/air`, `entity/air`: none); no `sounds.json` edit by 4B.
  5. R-BRACKET-TIER, R-SUFFOCATE (grep `YangchenSuffocation` for damage/air supply), R-WORLD (no edit kinds beyond the five + `coolLava`), R-FLIGHT, R-SPIRIT wiring (cooldown re-set and misfire in `AirTechnique` only), R-CHIWIRE (one branch).
  6. Every channel's `end` undoes what its `start` did (attributes, mayfly, effects, VFX handles).
  7. VfxSpec: sustained per-tick counts <= 6; vanilla sprites only `cloud`/`poof`; `keepAlive` on every channel/construct longer than 100 ticks.
  8. Shared-file touches match the ledger exactly (Abilities, AvatarBending, en_us, VfxRamp, FireWorldEdit, AbilityGameTestSupport, BenderCapability).
  9. Spec coverage table below is true.
- [ ] **Step 3:** Fix Critical/Important findings (sonnet implementer; opus if a fix fails twice), re-run the
green batch, ledger Minors. Commit fixes with the trailer of the model that wrote them.
- [ ] **Step 4:** Ledger `4B COMPLETE at <hash>`; do not merge to master (the controller merges).

---

## Spec coverage (self-review)

| Spec item (air spec / master spec) | Where |
|---|---|
| Abilities 1-5 (Novice): Air Blast (blast, kick, sustained push), Air Ball (ball, levitate, fruit pie), Air Shield (shield, stunning stance, cocoon), Air Swipe (crescent, redirect), Air Pull (pull, augment, gather) | Tasks 9-13 |
| Abilities 6-10 (Adept): Wind Run (run, wall, water, cannonball), Air Bomb (bomb, shockwave, explosion), Breath of Wind (jet, gale, amplify, twisting wind), Directed Funnel (funnel, aim, returning wind), Aircupressure (burst, catch) | Tasks 14-18 |
| Abilities 11-16 (Master, bracket-taught): Air Scooter (ride, hover, passenger, air wheel), Air Spout (spout, cloud board, cloudbending), Tornado (ranged, vortex, ride, merge), Air Blades (blade, staff crescent), Concussive Wake (laps, wide), Spiritual Projection (project, seek) | Tasks 19-24 |
| Section 10 open item: suffocation - Yangchen's non-lethal version only | Task 25 (R-SUFFOCATE) |
| Section 10 open item: unassisted flight | Task 26 (R-FLIGHT) |
| Spiritual awareness: cooldowns, misfire of charged abilities, regen | Tasks 1, 2, 7 |
| Chi conditions (open sky, altitude, autumn, wind; enclosed, deep; no negation) | Task 7 (4A's sampler, wired) |
| Glider staff: focus multipliers on every range/radius/damage; staff-preferred air blades; hanging flight pose | `AirCast.range/radius/damage`, Task 22, Task 26 |
| Air cushion / enhanced agility / hypersensitivity / reed in the wind / heat regulation / autumn | Plan 4A (passives); 4B's Air Bomb detects landing by tick sampling so 4A's fall cancel cannot hide it |
| Section 4: airbending-only doors (sustained Air Blast), gates spun by airbending, airball, wind chimes, incense, straw (spiral), sand painting, invention path (air scooter) | Plan 4C hooks, called through `AirLinks` (Tasks 2, 4, 5, 9, 16, 19); integration Task 27 |
| Section 9 sound: windup / release / impact / loop / pulse per technique, layered vanilla first, <= 8 hero cues | Plan 4C Tasks 13-14 (the code-side layering helper); 4B plays phases via `AirLinks.cueFor` (Tasks 2, 6) |
| Master spec 5.4 Air row + R-WORLD (push, extinguish, snow, shear, `air_cuttable`) | Tasks 3, 5 and every family |
| Master spec 7.2 windup -> release -> recover; pose reference section 4 | Task 8 (66 clips), R4B-ANIM, R4B-BREATH-ARMS |
| Deferred: air-surfing / windsurfing, Raava garb (R-SURF); bison mount, Bonding Day, bison polo (R-BISON); lethal suffocation and vacuum (R-SUFFOCATE); wingsuit (out of era); vortex soundproofing (R4B-VORTEX-SOUNDPROOF) | Technique mapping "Deferred" list |

Placeholder scan: every task has exact files, code, commands, expected results, sabotage lines and a
commit; the only cross-plan unknowns are 4A/4C names, isolated in `AirLinks` and called out as
D-rows with the instruction to use the ledgered name.
