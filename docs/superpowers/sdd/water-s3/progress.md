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
- `./gradlew test`: 1585 tests, 0 failures. `./gradlew runGameTestServer`: all 652 required passed.

## RESUME POINT
Recording the three families with the showcase recorder; then read the sheets, iterate, commit the
JPEGs to `docs/superpowers/evidence/water/`, merge origin/dev, report READY TO MERGE.
