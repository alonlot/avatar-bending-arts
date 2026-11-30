# lane-water-s2 progress (Plan 2D Tasks 10, 11, 12)

Branch `lane-water-s2` from origin/lane-water 1755b7c. Split S2 of the water abilities: Task 10
(#5 Ice Claws, #10 Ice Breath), Task 11 (#6 Water Cloak, #7 Ice Spear), Task 12 (#8 Ice Prison,
#9 Ice Sled). Binding: LANE_RULES.md, water/ability-preamble.md, the water spec section 2.

## Status
- Task 10 (#5 Ice Claws, #10 Ice Breath): done. Task 11 (#6 Water Cloak, #7 Ice Spear): done.
  Task 12 (#8 Ice Prison, #9 Ice Sled): done. All 18 ids implemented with every variant.
- Verified at the tip after merging origin/dev d160cee (S3, world, earth-world in) and origin/lane-water 9717bf0:
  `./gradlew test` 2032 tests, 0 failures, 0 skipped. `runGameTestServer` 1025 tests, 1021 passed,
  every S2 test green (two runs, the same 4 failures both times, none in S2 code or batches):
  BadgermoleGameTests.calmWearsOff (lane-earth-gear, on the integration known list),
  WaterWorldEditGameTests.placedIceMeltsBackInAHotBiome (lane-water, on the known list),
  CanalLockGameTests.canalLockFallsBackWhenBentAgain (water-world, arrived with this dev merge),
  FireStreamGameTests.theTrackingMissileDoesNotLockAnInvisibleCreature (fire, arrived with this dev merge).
  Before the latest dev merge (dev aa692d8): 963/964, only calmWearsOff.
- S3's master families keep the base usesCharge default (every variant), unlike ruling T8-4; so
  WaterChargeUsageTest pins only the Task 8 and 10-12 families.
- New GameTests: 31 (13 claws/breath, 10 cloak/spear, 8 prison/sled) in batches water_claws_breath, water_s2_dry, water_cloak_spear, water_prison_sled
  (each with an @AfterBatch restore). New JUnit: ConeMathTest 4, CondensationRulesTest 5,
  WaterCloakRulesTest 6, IceSpearRulesTest 3, IcePrisonRulesTest 3, IceSledRulesTest 3,
  WaterChargeUsageTest 1.

## Recorder judgement (run/showcase, contact sheets read; JPEGs in docs/superpowers/evidence/water/)
Three recording rounds. Round 1 showed the Ice Breath cone, the steam screen and the claw rake as almost
invisible (droplet sprite 0.22 x scale, VAPOR alpha <= 0.45) and the cloak arms as short hooks; fixed
by enlarging every S2 particle, filling the breath cone at several speeds, ribbon streams for the
breath and swirling ribbons in the clouds, three ice talons on each hand, longer cloak arms.
Round 4 (after dev aaea13af, the recorder camera fix; the JPEGs are from this round): particles now
face the camera and read as soft puffs. The breath tap shows white streams then an icy fog patch, the
claws show a frost burst at the hands, the cloak arms carry visible blue water. Nothing got worse.
Final judgement:
- Ice Claws: L shows three white ice talons forming on each hand and a bold claw slash (the arena
  dummies stand ~8 blocks off, so the rake whiffs in the recording; the hit is GameTest-proven).
  R: three darts fly and hit (dummies hurt). Shift: an ice sheath rides the hand. Good.
- Ice Breath: tap = white breath streams toward the targets (thin at the mouth, visible from ~2 blocks);
  hold = a dense churning freezing mist over the dummies (best of the family); R = a big white fog
  round the bender (reads as concealment; the swirl ribbons look a little like bright streaks);
  shift = water gathers in the hand. Acceptable; the tap is the weakest beat.
- Water Cloak: two large translucent water arms arch from the back over the shoulders and weave;
  octopus = six arms on three rows; shift = the arms turn icy white. No dummy within reach in the
  arena, so no strike is on film (GameTests prove strikes, grab, independent targeting, arrow swat).
- Ice Spear: spear and the five-disc fan fly and hit. Hold L over stone shows only the frost fizzle
  (canon: no water beneath, no spike - the arena dummies stand on stone). Anchor with the wall
  profile: the cell in front of the wall is the bender's own, so no block is placed (by design: never
  entomb); the GameTest proves placement at range.
- Ice Prison: tap = creeping ice runs to the dummy and shackles its feet in ice; hold = a full round
  dome of real ice over the dummy; R = encasement; shift = the ice line rises and throws a dummy. Strong.
- Ice Sled: the bender rides an ice board forward fast; R with the wall profile freezes steps and
  hooks up the wall; mist-stepping shows nothing on flat ground (it only acts off the ground).
- Poses come from the existing Tai Chi clips (WaterAnimations); none was missing or wrong enough to
  report. Gameplay happens at cast, the VFX at the clip strike (0.3-0.8 s later), as in Task 8.

## Red-first evidence (mutation -> failing line; each restored)
Run 1 (all mutations at once):
- `IceBreath.freezeSurfacesInCone` returns an empty list -> `icebreathfreezesawatersurfaceandchills failed! the freezing cone must turn real water to ice, froze 0`
- `WaterSourceRules.CONDENSATION_FAMILIES` without ice_claws -> `iceclawsworkoffcondensationalone failed! Ice Claws uses very little water: condensation suffices` (also iceDarts, theRake, gauntlet, and the existing `drygroundleavesonlycondensation`)
- cloak grab disabled -> `cloakdrawsrealwaterandgrabsanearbyhostile failed! and grab it (water rope)`
- `freezeTips` no-op -> `icespeartipsfreezethelivecloak failed! the tendril tips must freeze into ice spears`
- projectile reverse removed -> `cloakbatsanincomingarrowback failed! a tentacle must bat the arrow back, its z velocity is -0.1899...`
- `IceSpear.waterAt` finds nothing -> `icebergspikeeruptsfromthewaterbeneaththetarget failed! an iceberg spike must rise from the water at BlockPos{x=1, y=1, z=8}`
- anchor at `pick.surface()` -> `anchorplantsafootholdinthewall failed! the anchor must be planted on the near face of the wall at eye height`
- every tendril takes the nearest target: NOT caught by the first octopus test (knockback reorders the targets). Test tightened (a tick-7 check that two different creatures are struck).
Run 2:
- every tendril takes the nearest target -> `octopusformstrikesseveraltargetsindependently failed! by tick 7 two tendrils must have struck two different creatures, struck 1`
- `event.setAmount` removed -> `icegauntletparriesmeleeandcracksafterthree failed! a melee blow must be parried down to 4.0, got 10.0`
- Unrelated flake in that run: `FlameChargeGameTests.thedashkeepspushingalongthelinefadingthenends` ("the dash is running, elapsed 0"); not seen in the green runs.

## Rulings
Ruling: S2-1 family factories are `variants()` (T8-1), every family's L is the only charge reader where a hold exists (ice_breath, ice_spear, ice_prison); claws, cloak and sled read none - cost if wrong: ChargeUsageTest line.
Ruling: S2-2 `ConeMath` exists although 1D's `TargetingMath.inCone` is close: it excludes the apex and a zero axis and takes raw doubles for block scans - cost if wrong: one small duplicate class.
Ruling: S2-3 the ice gauntlet is a real construct (`IceGauntletConstruct`, ice riding the lead hand) plus a parry state in persistent data; it parries at most 3 melee blows (living direct attacker; no projectile, explosion or armour-bypassing damage) then cracks - the plan had an unlimited 10 s parry - cost if wrong: one constant.
Ruling: S2-4 Ice Breath L applies vanilla freeze ticks (the powder-snow frost overlay and shaking); the mist adds 6 a tick (vanilla thaws 2), so a creature in it freezes solid in about 2 s - cost if wrong: constants in CondensationRules.
Ruling: S2-5 the steam screen boils only liquid water sources it can see within 6 blocks (up to 3); with none it makes a thin 1.5-block wisp (condensation) - cost if wrong: a refusal instead.
Ruling: S2-6 Water Cloak draws real water (the held mass, else up to 2 source blocks); its water is not put back when it ends (the plan never did) - cost if wrong: remember origins as #1 does.
Ruling: S2-7 cloak targets: monsters (Enemy), mobs targeting the bender, the last attacker. Parry: vanilla projectiles reversed and re-owned; another bender's water projectile collapses, a fire projectile is put out (discarded, steam cue) - cost if wrong: steal it via counter-phase later (Task 13/14 scope).
Ruling: S2-8 frozen cloak tips thaw back to liquid after 200 ticks (D1 short-lived) - cost if wrong: a constant.
Ruling: S2-9 Ice Spear L and R take the held mass, else draw one source block (as #2 does); the spike (hold L) and the anchor do not draw - cost if wrong: one call.
Ruling: S2-10 the iceberg spike raises columns on the four sides of the target and under its feet spot only when no creature stands there (never entombs) - cost if wrong: none.

Ruling: S2-11 ChargeUsageTest on dev is scoped to fire and earth; water's pins moved to
`ability/water/WaterChargeUsageTest` (stream_the_water, water_bullet, ice_breath, ice_spear, ice_prison) -
cost if wrong: lane-water must add water_whip / water_shield there, not to ChargeUsageTest.
Ruling: S2-12 the recorder roster maps ice_sled_ramp and ice_spear_anchor to the existing
PROFILE_WALL_AHEAD (two lines in showcase/ShowcaseRoster, committed inside merge 2a8ae36) - cost if wrong: two lines.
Ruling: S2-13 Ice Prison / Ice Sled place ice without drawing source blocks (the gate requires a source in
range; the plan never drew) - cost if wrong: a drawSource call per cast.

## Unverified / open
- No audio listened to (no device). Cue ids exist in the catalog (water.<family>.windup/release/impact/loop).
- Sled riding was watched only in the recorder (no player input); dismount by sneak is vanilla, untested.
- Mist-stepping never filmed off the ground (no recorder profile for it).
- The gauntlet / sled are drawn by lane-water's faceted ice chunk; the cloak and clouds are particles and
  ribbons only (no body mesh), by design.

## Resume point (PAUSED by the coordinator)
Done: Tasks 10, 11, 12 complete; tip d855f48 pushed, READY sent (0aabfa0 code, d855f48 docs/evidence).
In flight: nothing (no agents, no builds running, no uncommitted work).
Next step on RESUME: merge origin/dev, re-run test + runGameTestServer, act on coordinator feedback;
any further code goes to Sonnet sub-agents (owner rule). lane-water's whip/shield ids go into
ability/water/WaterChargeUsageTest when that lane merges.
