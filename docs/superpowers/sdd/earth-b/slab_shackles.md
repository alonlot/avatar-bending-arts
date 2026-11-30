# Slab Shackles (#6), Plan 3B Task 10 (agent A, branch earth-b-a)

Ids: `avatarbending:slab_shackles` (ADEPT, 12 chi, 60 t, PRIMARY, usesCharge) and
`avatarbending:slab_shackles_slab_shackles` (ADEPT, MODIFIER, 14 chi, 80 t).

## What each input does
- **L, rock cuffs**: forgiving aim (look ray, else nearest creature within a 10 degree cone, 12 blocks,
  ground-contact range scaling). Rock plates of the ground under the target (or a bendable block right
  beside its feet) snap up round its legs; `EarthBindings.Kind.ROCK_CUFFS` for 60 t (x jing release, cap 400).
  The rock is a `RockBindingConstruct` (CUFFS), no world write. Snap crunch + sound on tick 3 (the clip's clap).
  `SlabShackles.cuff(level, owner, target, ticks, abilityId)` is public: Earth Gauntlet's trap glyph reuses it.
- **Hold, earth sinking**: one real block is dug from under the target (journalled, stays), the target is
  carried down into the pit over 10 ticks (eased; teleport + zeroed motion so gravity does not drop it at once),
  and the ground closes round the body at the surface: waist high for a hold, chest high for a deep hold
  (charge >= 0.8, also 1.5x hold time). `EARTH_SINKING` binding, 120 t (180 t deep). Ground that cannot be dug
  (planks, concrete) falls back to rock cuffs.
- **R, slab shackles**: only on a target that is rooted (any earth binding), downed (sleeping / crawling on land)
  or slowed (Slowness); otherwise action-bar refusal and nothing is taken. Two real blocks are taken from the
  ground on the target's two sides (across the bender's line of sight), rise lying outward, and clap shut over
  the arms on tick 11; `SLAB_SHACKLES` binding (immobile, weakness, mining fatigue, attacks cancelled), 100 t.
  When the shackles let go (expiry, earth smash, death) the slabs settle back into their holes if still empty.
- **Hold feedback (LB-2)**: `SlabShackles.chargingTick` (the shared `EarthChargeTicker` hook from 84c66f0)
  every second tick: dust at the bender's feet; round the aimed creature a ring of cracking ground that
  tightens with the charge, plus grit spat up past the hold threshold; a low grind every 8 ticks.

## Files
New: `ability/earth/SlabShackles.java`, `SlabShacklesSlabShackles.java`, `SlabShacklesVfx.java` (every
particle), `SlabShacklesBootstrap.java`, `core/earth/SlabShacklesRules.java`,
`entity/earth/RockBindingConstruct.java`, `client/earth/RockBindingRenderer.java`,
`gametest/earth/SlabShacklesGameTests.java` (batch `slab_shackles`, 10 tests),
`build_scripts/earth/generate_slab_shackles_clips.py` + 4 clips, tests `SlabShacklesRulesTest` (6),
`SlabShacklesDefinitionTest` (2).
Shared-file touches (append / one line): `EarthAbilities.bootstrap` (1 hook line), `EarthEntities`
(ROCK_BINDING), `EarthRenderers` (1 line), en_us.json earth block (9 keys), `ShowcaseStage` (1 hook line +
private `slabShacklesStage`), `EarthAnimationClipsTest` (exact Earth Fists list -> containsAll, + a Slab
Shackles test), `ChargeUsageTest` / `ChargeReaderGuardTest` (slab_shackles added to the known charge readers).

## Clips (Hung Gar, horse() from generate_earth_fists_clips.py: splayed, forward-angled legs, body drop)
- `slab_shackles_windup` 0.6 s: sink into the horse stance, hands rise open and wide (mantis trap set).
- `slab_shackles_sink_loop` 1.2 s loop: two-palm press chest -> knee in a widening stance, tremor at the bottom.
- `slab_shackles_release` 1.0 s: lead knee lifts, heel stamps as the wrists clap shut (0.15 s = cuff snap),
  fists drive down to the knees in the deepest stance, hold, recover.
- `slab_shackles_shackles` 1.4 s: arms sweep low and wide (scoop), heave up wide, clap at chest (0.55 s =
  slab clap tick), rebound, hold, recover.
Cues: `earth.slab_shackles.{windup,release,impact,loop}`, hero `earth.hero.earth_grind_loop`.

## Rulings
- Ruling LB-A1: sinking digs ONE block, deep hold closes the ground higher (chest) and holds longer, instead of
  the plan's 2-deep pit - recording 1 showed a 2-block creature fully buried (invisible, and not canon: Fong
  sinks Katara to the neck) - cost if wrong: a deeper pit later is a one-constant change.
- Ruling LB-A2: the binding rock is its own construct (`RockBindingConstruct`, CUFFS / SINK / SINK_DEEP /
  SHACKLES) drawn by its own renderer with the carried block's model, rather than a new EarthBlockConstruct
  mode - the shapes need several shaped pieces following a living target's yaw; it lives exactly as long as
  the `EarthBindings` binding; never saved - cost if wrong: re-skin in the VFX toolkit later.
- Ruling LB-A3 (engine finding): for a cast that emits no VfxSpec, `CUseAbilityPacket` broadcasts RELEASE with
  the CHARGE id (the family root), so a MODIFIER/SHIFT variant's own release clip never plays. Slab shackles
  emits an empty cast-start VfxSpec so `CastAnimations` plays the variant's clip (the engine's own path).
  Earth Fists' smash had the same problem (lane-earth fixed it its own way in 84c66f0). Not fixed in the engine.
- Ruling LB-A4: cuffs need bendable ground at or right beside the target's feet (no world write); the hold
  falls back to cuffs where the ground under the target cannot be dug - cost if wrong: tuning.
- Ruling LB-A5: the slabs are real ground (taken, journalled) and are put back into their holes when the
  shackles let go (if still empty) - conserving, and nothing is left floating - cost if wrong: holes remain
  only if something filled the hole meanwhile (then the slab crumbles).
- Ruling LB-A6: showcase hook keyed by family: the concrete distance mark under dummy 1 becomes smooth stone
  (concrete is not earth: sinking needs to dig there), and for the R take every dummy is slowed (Slowness II),
  because the roster cannot chain a cuff and a shackle in one take.
- Ruling LB-A7: aim is forgiving (look ray, then a 10 degree cone) - spec passive "lack of need for precision".
- No damage from any input (restraint techniques); rock cuffs / glyph cuffs need an online owner to draw the
  rock (an offline glyph maker's cuffs still bind, with grit only).

## Fail-first (each shown red, then restored)
- Unit: `SlabShacklesDefinitionTest` red before the classes existed (compile failure). `SlabShacklesRulesTest`:
  `sinkDepth` mutated to always 2 -> `aTapDoesNotSink...` red.
- GameTests, mutation run 1 (6 red, as expected): landsOn forced true -> `RefusedOnAFreeTarget`; cone fallback
  removed -> `AimIsForgiving`; sinking failure no longer falls back to cuffs -> `SinkingOnUndiggableGroundStillCuffs`;
  construct ignores the binding -> `ConstructsBreakWhenTheBindingBreaks` and `CloseOnACuffedTargetAndSettleBack`;
  `@SubscribeEvent` removed from `EarthBindings.onAttack` -> `CancelTheWearersAttacks`.
  (Removing only the pull teleport did NOT turn the old sink test red: gametest husks keep physics and fell into
  the pit; that is why the progressive check exists.)
- Mutation run 2: no dig -> `EarthSinkingPullsTheTargetDown` + `AHalfHoldSinksOneBlock` red (old 2-deep version).
- Mutation run 3: pull teleport removed -> `EarthSinkingForcesTheTargetDown` red ("not dropped at once").

## Recording judgement (run/showcase/slab_shackles, third recording, after the lane-earth-b merge)
Evidence: `docs/superpowers/evidence/earth/slab_shackles_{primary_tap,primary_full,modifier_tap}{,_caster}.jpg`
and close-ups `slab_shackles_closeup_{cuffs,sink,shackles}.jpg` (crops of the recorded frames).
- Tap (cuffs): two ticks after the release a knee-high box of jagged stone plates with rubble round it encloses
  the zombie's legs and stays for the binding; the caster lifts the knee, stamps, claps forward and drives the
  fists down into a deep horse stance, then recovers. Reads. Weak: smooth stone on a smooth-stone floor is low
  contrast in the wide shot (on dirt/grass it would pop); the windup is not seen on a 2-tick tap (by design).
- Full hold: during the 1.8 s hold grit and a crack ring churn round the zombie's feet and the caster sits in a
  wide, low horse stance pressing both palms down to the knees (clearly Hung Gar from the camera's side view).
  On release the zombie is carried down a block and the ground closes to its chest with rubble heaved round it;
  its head stays visible above the rock (fixed after recording 1 where it vanished; and after recording 2 where
  the collar hid the head).
- R (shackles, pre-slowed dummies): two slabs tear out of the floor beside the zombie leaving two real holes,
  rise lying outward, then swing in and clamp the torso; they turn with the zombie. The caster's own shackles
  clip plays (scoop low, heave, clap at chest in a deep stance) - recording 1 showed the root's clip instead
  (Ruling LB-A3). Weak: the slabs read as two thick plates hugging the torso rather than clearly triangular;
  a zombie's forward-held arms poke out in front of them.
- Iterations: 3 recordings (1: buried target, bowing torso, wrong R clip; 2: fixed, collar too high;
  3: final, on the merged horse() stance with the stamp).

## Verified
`./gradlew test` 1807/0 (after the lane-earth-b merge); `runGameTestServer`: see the report (one creatures-lane
bison test failed once after the merge, not in this family; re-run noted in the final report).
