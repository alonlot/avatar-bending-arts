# Sand Spout (#11) - Plan 3B Task 15 (agent B, branch earth-b-b)

Spec row (earth spec section 3, #11): L a whirling column of sand that lifts and disorients; hold a
taller spout, ridden for travel; R compact sand into a hard projectile, or into firm footing
underfoot. Animation: deliberately NOT Hung Gar - circular and continuous, weight high, feet light,
both arms describing long spirals. Sand only. Earth spec 5: the Si Wong sandbender set (head wraps
and goggles) gives immunity to sandstorm blindness and "pairs with Sand Spout".

## What ships
| Input | Id | What it does |
|---|---|---|
| L tap | `avatarbending:sand_spout` | a SandSpoutConstruct rises (0.6 block/tick to 3 blocks; full Jing up to 6) under the creature in the look cone (else the aimed sand, else the sand 5 blocks ahead); whatever stands in it is pulled to the axis, thrown up (0.42/tick), spun 35 deg/tick and, once, given nausea 5 s + slowness 2 s; 40-tick life; never a world edit |
| L hold (charge >= 0.35) | `avatarbending:sand_spout` | standing on sand: a spout rises under the bender (4-10 blocks by charge, x Jing, max 12), the bender rides its top; once risen it travels 0.28 block/tick along the rider's look while the ground under it is sand; off sand (or when the rider dismounts, or its 100-200 tick life ends) it SLUMPS - sinks 0.9 block/tick with the rider on it - then collapses into grit |
| R (look level / at a target) | `avatarbending:sand_spout_compaction` | a sand block (aimed, else 1-2 ahead of the feet) is pulled out, squeezed while it rises (drawn shrinking 1.5 -> 1.0, sand spiralling in) into sandstone (red sand -> red sandstone), pushed on the clip's beat (11 ticks): 6 damage x Jing, earth projectile, lands as a real block |
| R (look down, pitch > 60) | `avatarbending:sand_spout_compaction` | the 3x3 of sand underfoot packs into sandstone: firm footing |

On any non-sand ground every input fizzles (a few grains of the ground, a low windup cue; chi and
cooldown are spent: the earth did not answer).

Entity `avatarbending:sand_spout` (SandSpoutConstruct, synced height / ridden / sand state), renderer
`client/earth/SandSpoutRenderer` (the sand block's own model: a stack of turning half-block slabs,
wide at the foot, pinched waist, flared top, each slab further round; two sand clumps orbit it).

Clips (`build_scripts/earth/generate_sand_spout_clips.py`): `sand_spout_windup` 0.6 s,
`sand_spout_spiral_loop` 1.2 s loop (both arms on big pitch+roll circles a quarter-turn apart, torso
and head turning with them, light alternating foot lifts, body raised 0.84 px onto the toes),
`sand_spout_release` 1.0 s (dip, then both arms flung overhead at 0.4 s with the body highest, open
out and circle down), `sand_spout_compaction` 1.0 s (spiral closes, hands clap and squeeze at 0.4,
two-handed push at 0.55 = the 11-tick lift). Every clip keys head, torso, both arms, both legs and
the body; none sinks the body (the clip test asserts weight high and long arm spirals instead of the
Hung Gar drop).

Sounds (by name): `earth.hero.sand_hiss` (every cast; slump), `earth.sand_spout.release` (spout
rises, ridden spout, the compacted stone leaving), `earth.sand_spout.loop` (a standing column, every
second, pitch rising with height), `earth.sand_spout.windup` (sand pulled; hold feedback every
second; low and quiet on a fizzle), `earth.sand_spout.impact` (footing).

VFX all in `SandSpoutVfx` (whirl, caught, erupt, slump, collapse, charge whirl, squeeze, compacted,
pulled, footing, fizzle); the compacted stone's flight/landing is the shared EarthConstructVfx.

## Rulings
Ruling: S-1 sand = the vanilla `minecraft:sand` block tag (sand, red sand, suspicious sand - the last
  has a block entity, so it is never bendable anyway) - plan ruling "sand only" - cost if wrong: none.
Ruling: S-2 the Si Wong head wrap (EarthArmorEffects.immuneToDustBlind) protects a PLAYER from the
  spout's disorientation (the plan names it only for Dust Cloud; earth spec 5 says the set "pairs with
  Sand Spout" and the disorientation is sand in the eyes); a goggled player is still lifted - cost if
  wrong: one predicate.
Ruling: S-3 the ridden spout does not drop its rider from the top when it leaves sand, its life ends
  or the rider steps off: it slumps (sinks fast with the rider on it) and then collapses - the plan's
  instant collapse dropped the rider up to 12 blocks; "collapses off sand" is kept as the end of the
  ride - cost if wrong: a riskier ride.
Ruling: S-4 the ridden spout grows first and only travels once risen (0.28 block/tick along the
  rider's horizontal look): the spec's "ridden for travel" without a separate steering input; sneaking
  dismounts (vanilla), which slumps it - cost if wrong: travel feel.
Ruling: S-5 aim (LB-2): spout under the creature in a 10 degree look cone (at its feet), else the aimed
  sand, else the sand 5 blocks ahead (Mire's aim); compaction's source is the aimed sand, else the sand
  1-2 blocks ahead of the feet - cost if wrong: aim feel.
Ruling: S-6 the clip test's Hung Gar body-drop rule (>= 1.5 px) does not apply to `sand_spout_*`
  clips; they are held to the spec's opposite instead (body never below -0.3 px and rising >= 0.5 px;
  each arm's loop swings >= 90 deg of pitch and >= 50 deg of roll) - cost if wrong: none.
Ruling: S-7 hold feedback is the family's own server tick subscriber (`SandSpoutCharge`, like
  MireCharge): sand spiralling up round the feet, higher with the charge, only while standing on sand
  - cost if wrong: fold into a shared hook later.
Ruling: S-8 showcase staging: a sand patch (two deep, sandstone under) for every Sand Spout take
  (ShowcaseStage, keyed by family id). Footing (look down) cannot be performed by the director (fixed
  3 degree pitch): GameTest only - cost if wrong: one more staged take.
