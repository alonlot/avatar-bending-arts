# lane-water-s2 progress (Plan 2D Tasks 10, 11, 12)

Branch `lane-water-s2` from origin/lane-water 1755b7c. Split S2 of the water abilities: Task 10
(#5 Ice Claws, #10 Ice Breath), Task 11 (#6 Water Cloak, #7 Ice Spear), Task 12 (#8 Ice Prison,
#9 Ice Sled). Binding: LANE_RULES.md, water/ability-preamble.md, the water spec section 2.

## Status
- Task 10: code + tests in 500ae33. GameTests green (707/707 with Task 11). Red-first done. Recording: see below.
- Task 11: code + tests in 500ae33. Same run. Red-first done.
- Task 12: in progress.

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

## Unverified
- Not watched in a client yet: see the recording judgement below once done.

## Resume point
Tasks 10+11 committed 500ae33 (+ octopus test tightening uncommitted). Task 12 code written,
not yet registered/compiled; recording of 10+11 running.
