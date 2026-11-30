# lane-water-s3 progress (Plan 2D Tasks 15 and 16)

Branch `lane-water-s3` from `origin/dev` (c747596). Coordinator: session_01RfGAouYW6XPdgB7P1aKzJR.
Scope: #14 Healing, #15 Plantbending (+ Huu's vine construct), #16 Bloodbending.

## Done
- Pure rules + JUnit: `core/water/HealingRules`, `PlantbendingRules`, `BloodbendingRules`
  (+ `MasterWaterRulesPurityTest`).
- Abilities: `ability/water/Healing`, `Plantbending`, `Bloodbending` (8 ids).
- Constructs: `entity/water/HealingConstruct` (channel, heal pulses, glow), `VineBindConstruct`
  (rooted, slowed, arm-bound), `BloodHoldConstruct` (hold/drag, marionette strikes, twitch),
  `HuuVineGolem` (iron-golem body, P-8) + `WaterEntityAttributes`, `client/water/HuuVineRenderer`,
  texture `build_scripts/water/gen_huu_vine_texture.py` (procedural, painted onto the golem UV boxes).
- Visuals in one place per family: `HealingVfx`, `PlantbendingVfx`, `BloodbendingVfx` (+ body
  points `MasterBody`). New ramp `VfxRamp.SWAMP` (wire id 21, water block 16-31).
- GameTests: `HealingAndPlantGameTests` (19, own batch `water_master`), `BloodbendingGameTests`
  (7 in `water_full_moon`, 1 in `water_bloodbending_off`, 1 in `water_master`).
- Showcase staging: `showcase/WaterMasterStaging` (one hook line in `ShowcaseStage.stage`).

## Shared-file edits (append-style)
- `WaterAbilities.build()`: 3 lines (Healing, Plantbending, Bloodbending `variants()`).
- `registry/WaterEntities`: HEALING (`healing_water`), VINE_BIND, HUU_VINE, BLOOD_HOLD.
- `client/water/WaterConstructRenderers`: 4 lines.
- `en_us.json` water block: 4 entity keys, 16 ability keys (after `entity.avatarbending.water_mass`).
- `primitive/VfxRamp` + `primitive/water/WaterRamps`: SWAMP.
- `ShowcaseStage.stage`: one call to `WaterMasterStaging.apply`.
- Tests: `ChargeUsageTest` (+8 ids), `ChargeReaderGuardTest` (+3 classes).

## Rulings
- Ruling S3-10: world changes that the eye must see with the punch (drain, Huu's vine) wait for the
  release clip's strike (`StrikeTimer`); body effects (heal pulse, bind, grip) start on the cast so
  the cast path stays testable at once; their visuals wait for the strike - cost if wrong: <1 s.
- Ruling S3-1: the plan's static `family()` clashes with `Ability.family()`; the factories are
  `variants()` - cost if wrong: a rename.
- Ruling S3-2: Bloodbending costs 24 chi / 180 ticks (marionette 26 / 190), not the plan's 25/200
  and 30/240: `LightningDefinitionTest` pins Lightning (30 / 200) as the costliest, slowest ability
  of the whole roster - cost if wrong: a balance tweak (full moon halves the cost anyway).
- Ruling S3-3: healing is a channel (pulses every 10 ticks, first pulse on the cast) so the glow
  is visible for its length; a full hold heals 4x a tap; hands in water x1.5 - cost if wrong: tuning.
- Ruling S3-4: spirit water = a vial of Spirit Oasis water (`avatarbending:spirit_oasis_vial`, Plan
  B id) held in either hand: L or R pours it (one use, leaves a glass bottle), the channel heals 3x
  and also cleanses. Recognised by id through a settable predicate (`Healing.setSpiritWaterCheck`)
  until lane-water-gear lands - cost if wrong: the vial's revive is the only other use.
- Ruling S3-5: seize grips foliage AND roots (grass block, moss, mud, rooted dirt, podzol with air
  above); drain withers foliage only (never ground) - cost if wrong: seize works in more places.
- Ruling S3-6: one bloodbending grip per bender (a new cast releases the last body) - cost if
  wrong: none.
- Ruling S3-7: Healing constructs do not count as held water for conductivity (the kind is set
  after spawn; WaterConstruct has no pre-add hook) - cost if wrong: a small passive gap.
- Ruling S3-8: Plantbending's own visuals use vanilla block particles of the real plants (server
  `sendParticles`) next to the VfxSpec parts; the engine has no block-particle emitter yet.
- Ruling S3-9: no new animation clips; the existing `water_healing_*`, `water_plantbending_*`,
  `water_bloodbending_*` clips are used as bound in WaterAnimations.

## Red-first evidence (each break applied, run, restored)
- Healing ally without the Enemy check -> `healinghealsanallybutneverahostile failed! a hostile is never healed`
- cleanse + removeAllEffects -> `cleanseremovespoisonwitherandconfusiononly failed! healing does not repair everything: other effects stay`
- drain without wither -> `drainwithersplantsandrefillstheskin failed! draining must leave real plants withered (0 dead bushes)`
  and `drainwithoutaskingathersaheldmass failed! the drained leaves are gone`
- vine bind without rooting -> `seizebindsatargetamongtheplants failed! a bound target is rooted in place (0.66 vs unbound 0.66)`
  (the first version of this test stayed green: the leaves beside the zombie stopped it; now
  compared against an unbound control zombie)
- marionette without doHurtTarget -> `marionetteforcesthepuppettostrike failed! the puppet must be forced to strike its neighbour`
- WaterCastRules without the full-moon check -> `bloodbendingisrefusedoutsidethefullmoon failed! no full moon, no bloodbending (spec 2.3)`
- `BloodbendingRules.resists` = false -> `BloodbendingRulesTest > onlyMasterWaterbendingPlayersResist() FAILED`,
  `masterwaterbendersresistthehold failed!`, `amasterwaterbenderbreaksthegripafterthewindow failed!`

## Verification
- Before the recorder fixes: test 1585/0, GameTests 652/652. After: test green, GameTests 653/653.

## Recorder iterations
Run 1 (sheets read): healing glow read white and thin; the ally was poisoned in every take, so it
flashed red; plants withered 0.9 s before the drain streams; Huu's construct rose before its effect;
the bloodbending victim kept rising out of frame (bug: the pull's upward floor replaced gravity every
tick); after release every bender dropped to neutral while its channel still ran.
Fixes: `StrikeTimer` (world changes land on the release clip's strike), constructs dark until the
strike, `MasterPose` (the family's loop clip is held while a channel lasts, RECOVER at the end),
hovering grip + regression GameTest (red-first: `theheldbodyhangsatthegripanddoesnotkeeprising
failed! ... feet y -55.73 ... grip -57.76`), bluer water band + silvery glow for healing, staging
without foreground leaf cubes. Run 2 + bloodbending run 3 (strings from the raised claws).

## Judgement (evidence: docs/superpowers/evidence/water/healing_*, plantbending_*, bloodbending_*)
- Healing: the windup bends over the pool; after the strike a deep-blue water band with a silvery
  edge spirals along the body while the healer holds the palms-forward loop pose, then relaxes. R
  sends an arcing blue stream onto the villager with a glow around it. Reads as healing. Weak: the
  palm "glove" orbs are small; faint falling droplet streaks appear 2-5 blocks ahead of the healer
  in the glove takes and I have not found their source (open finding F1).
- Plantbending: seize - green vines leap from the thicket and coil the dummy for 2-5 s (readable,
  partly hidden by the grass). Hold - Huu's moss golem heaves up with a green spiral and leaf
  burst, walks to the dummy and throws it: the strongest take. Drain - the plants turn to dead
  bushes as water arcs from each into the palms, on the same beat. Liquids - the water arcs out of
  the bottle; the held mass it becomes is the Stream the Water construct (S1 Task 8 owns its look)
  and today reads only as sparse falling droplets (finding F2).
- Bloodbending: at a full-moon night (night vision on the camera only) taut red strings run from the
  raised claws to the victim's head, shoulders and hips; the dummy is dragged in to 4 blocks and
  hangs 1 block up for the whole hold while the bender keeps the rigid claw pose; the marionette
  walks the dummy in stiff steps into the others and forces strikes. Weak: the victim's own limbs
  cannot be posed (vanilla mob models), so "rigid twitching" is only yaw jerks.
- Sound: not heard (no audio device); all beats go through `WaterSoundCues.playFamily`.

## Open findings
- F1 unexplained falling droplet streaks ahead of the healer during glove takes (cosmetic).
- F2 plantbending_liquids depends on the held mass's look (Task 8, S1).
- F4 (other lanes, pre-existing) `WaterWorldEditGameTests.placedIceMeltsBackInAHotBiome` (lane-water)
  and `FlyingBisonGameTests.aDrivenBisonTakesOffClimbsThenSinksAndLands` (lane-creatures) depend on
  where their GameTest plot lands: on plain origin/dev (9a6d0a7), adding 7 EMPTY tests to batch
  water_full_moon makes both fail on every run (806 tests, 2 failed); dev itself passes 799/799.
  My bloodbending tests therefore run in their own batch `water_blood_moon` (no shift of those
  plots). Owners should make the two tests independent of plot terrain.
- F5 (water-world, pre-existing race) `WaterScrollLootGameTests.prisonChestNeverYieldsHamasScrollWhenDisabled`
  failed in 2 of 5 runs on this branch, at the start of the run before any of my tests: the test
  toggles an autosaved Forge server config, and a file-watcher reload can restore the on-disk value
  mid-test. Same family as the listed flake `bloodbendingServerFlagRefusesEvenAtFullMoon`.
- F3 Huu's vine golem uses the vanilla iron-golem crack overlay when damaged (vanilla texture over
  the moss) - cosmetic.

## Verification after merging origin/dev (9a6d0a7)
- `./gradlew test`: green (1812 tests; dev scopes ChargeUsageTest to fire+earth, my water ids
  removed from it again). `./gradlew runGameTestServer`: All 826 required tests passed (run gt8);
  earlier runs: F4 before the batch move, F5 twice, the listed fire-breathing sustained-VFX flake once.
- Test hygiene: bloodbending tests discard the mobs they move; the golem fight test discards its
  golem by owner in a wide box (a marionette puppet or a flung zombie can leave the plot).

## Re-record after the recorder camera fix (dev aaea13af, merged d36594e5)
Particle billboards in the earlier sheets faced the player's view, not the camera, so every
particle judgement above was made on edge-on sprites. F1 ("unexplained streaks") was exactly that:
camera-facing, they are droplets. Seen correctly, the healing glove was an overdose (sustained
emitters spawn their count EVERY tick): big white blobs hid the healer. Retuned in b059df0d (per-tick
counts 1-3, smaller scales); re-recorded: the blue band and a sparse ring of glowing droplets
circle the healer, the body stays readable, R shows the arcing stream onto the villager, the
cleanse shows black ink drawn out of the villager. Plantbending and bloodbending re-recorded with the
fixed camera: vines, Huu's construct, drain streams and blood strings read as judged before; the
liquids take now shows a blue water mass (lane-water's new held-mass look is not merged here yet).
All evidence JPEGs replaced with the fixed-camera sheets. F1 closed.
GameTests after merging dev: 971 run, 1 failed, `BadgermoleGameTests.calmWearsOff` (known on dev,
owner lane-earth-gear), twice. Unit green.
Open: branch `lane-water-s3-merge-wip` (d8ba7646) holds a merge of origin/lane-water plus the switch
of the bloodbending flag test to `WaterConfig.overrideBloodbendingEnabled`; it fails ChargeUsageTest
(semantic merge: dev scopes it to fire+earth, lane-water added stream_the_water/water_bullet). Editing
that test is another lane's file; waiting for the owner's / coordinator's decision. Until then the
flag test still uses `.set()` (against the new LANE_RULES).

## Bloodbending pose rework (coordinator review: caster pose too plain)
Sonnet sub-agent (owner rule): 7f23a338 reworked the 4 bloodbending clips (hunched, braced-back
puppeteer, raised elbows, step-eased alternating elbow jerks, head twitches; loop 1.6 s held through
the grip), 3f42c198 made the victim jerky (moves on 2 of 6 ticks, frozen between; head pitch yank;
JUnit red-first shown). Unit 1972/0; GameTests 971, only the known calmWearsOff failed.
Re-recorded and read (fixed camera): the bender now holds a strained, deeply hunched claw pose
with braced legs for the whole hold and relaxes at the end - unmistakably not Tai Chi; strings and
blood beads read; the marionette walks the dummy into the others and forces strikes. Limit: the
rig has no fingers, so the "claw" is arms and hunch only; the hunch may be slightly overdone.

## Integration (coordinator, dev after d1591497)
The coordinator merged lane-water-s3 d1591497 with lane-water into dev (1047/1047) and made the two
integration fixes there: my 8 ids joined lane-water's WaterChargeUsageTest, and the bloodbending flag
test uses `WaterConfig.overrideBloodbendingEnabled`. Branch `lane-water-s3-merge-wip` is obsolete.
After merging that dev into this branch (with the pose rework): unit green, GameTests All 1047 passed.

## RESUME POINT (PAUSED by the coordinator, owner order, 2026-11-30 ~22:10)
- Done: Plan 2D Tasks 15+16 and the bloodbending pose rework; lane-water-s3 c4305421 reported READY
  TO MERGE (unit green, GameTests 1047/1047); the coordinator merged it into dev locally.
- In flight: nothing. No agents, no builds running. Branch lane-water-s3-merge-wip is obsolete.
- Queued but NOT started (ignored until RESUME): the water review pass - branch lane-water-review
  from origin/dev once the coordinator confirms dev is pushed; record every water family/variant;
  write docs/superpowers/sdd/water-review/review.md (family, variant, verdict, what is wrong, owner);
  fix animation/timing via sonnet sub-agents only (no WaterLook/WaterConstructRenderer edits); VFX
  findings to the coordinator and lane-water; evidence under docs/superpowers/evidence/water/review/.
- Exact next step on RESUME: wait for the coordinator's "dev pushed" confirmation, then
  `git fetch origin && git checkout -b lane-water-review origin/dev`.
