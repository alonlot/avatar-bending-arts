# Sand Spout (#11) - Plan 3B Task 15 (agent B, branch earth-b-b)

Spec row (earth spec section 3, #11): L a whirling column of sand that lifts and disorients; hold a
taller spout, ridden for travel; R compact sand into a hard projectile, or into firm footing
underfoot. Animation: deliberately NOT Hung Gar - circular and continuous, weight high, feet light,
both arms describing long spirals. Sand only. Earth spec 5: the Si Wong sandbender set (head wraps
and goggles) gives immunity to sandstorm blindness and "pairs with Sand Spout".

## What ships
| Input | Id | What it does |
|---|---|---|
| L tap | `avatarbending:sand_spout` | a SandSpoutConstruct rises (0.6 block/tick to 3 blocks; full Jing up to 6) under the creature in the look cone (else the aimed sand, else the sand 5 blocks ahead); whatever stands in it is pulled to the axis, carried up (0.42/tick) to just above the column's top and held there, spun 35 deg/tick and, once, given nausea 5 s + slowness 2 s; 40-tick life; never a world edit |
| L hold (charge >= 0.35) | `avatarbending:sand_spout` | standing on sand: a spout rises under the bender (4-10 blocks by charge, x Jing, max 12), the bender rides its top; once risen it travels 0.28 block/tick along the rider's look while the ground under it is sand; off sand (or when the rider dismounts, or its 100-200 tick life ends) it SLUMPS - sinks 0.9 block/tick with the rider on it - then collapses into grit |
| R (look level / at a target) | `avatarbending:sand_spout_compaction` | a sand block (aimed, else 1-2 ahead of the feet) is pulled out and carried as a HELD construct up to chest height while it is squeezed (drawn 1.35 -> 0.75, sand spiralling in), cracks into sandstone (red sand -> red sandstone; `fuse`) on the clip's beat (11 ticks) and is thrown at the creature looked at (`aimAt`): 6 damage x Jing, earth projectile, lands as a real block; a small jolt at the crack, a camera shake + debris/dust where it stops |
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
Ruling: S-7 hold feedback runs through the shared `EarthAbility.chargingTick` (EarthChargeTicker):
  two textured sand ribbons spiralling up round the bender (higher with the charge) plus block-grain
  streams and a dust ring, only while standing on sand - cost if wrong: none.
Ruling: S-8 showcase staging: a sand patch (two deep, sandstone under) for every Sand Spout take
  (ShowcaseStage, keyed by family id). Footing (look down) cannot be performed by the director (fixed
  3 degree pitch): GameTest only - cost if wrong: one more staged take.
Ruling: S-9 VFX engine use (controller, after the vfx-engine merge): the column's two spiralling
  streams and the hold streams are textured VFX ribbons, the eruption a SHOCKWAVE ring, dust/debris
  are engine sprites, compaction's crack and impact add camera shake; all in SandSpoutVfx. The colour
  is the existing tan `VfxRamp.AIR_DUST` (earth's ramp wire ids 4-7 belong to lane-earth's coming
  EarthLook; swap to its sand ramp then) - cost if wrong: one ramp constant. Ribbons draw additive,
  so the streams read pale (sunlit sand) rather than sand-brown.
Ruling: S-10 while riding, the server broadcasts the root's LOOP phase to the rider after 20 ticks (the
  spiral loop plays on the spout) and RECOVER when the spout slumps/collapses - cost if wrong: a
  stuck loop if a RECOVER is lost (it also ends on the next cast).
Ruling: S-11 a caught creature is carried to just above the column top and held there spinning, not
  shot out of it (round 1 threw the zombie out of frame) - cost if wrong: tuning.
Ruling: S-12 Mire was checked against the VFX toolkit and stays on vanilla block particles: no engine
  ramp or sprite reads as wet mud (DUST/SMOKE ramps are grey or tan) - cost if wrong: re-skin later.

## Tests
- JUnit `SandSpoutDefinitionTest` (3), `EarthAnimationClipsTest` (+1: weight high, long arm spirals,
  the compaction beat = 11 ticks).
- GameTests `SandSpoutGameTests` (11, batch `sand_spout`): lifts and disorients (level look at a
  husk, no world edit); needs sand (tap and hold); ridden over sand (vehicle, height, carried up);
  collapses off sand (travelled > 4 blocks, gone, rider set down, never far past the edge); goggles
  keep the sand out (bare player confused, goggled not, still lifted); footing 3x3 top layer only;
  thrown projectile (sand held, sandstone by the beat, hits, earth projectile damage, nothing drops);
  aimed wall sand pulled; compaction needs sand; hold whirl only on sand (+ shared ticker smoke run).

### Fail-first (shown red)
- JUnit: Sand Spout's registration removed -> both definition tests red (+ clip test); the spiral
  loop's body forced to -2 px -> `sandSpoutClipsKeepTheWeightHighAndSpiralTheArms` red. Restored.
- GameTests, one run with six mutations (2026-11-30 20:19), exactly seven red: `sandspoutneedssand` and
  `sandcompactionneedssand` (isSand always true), `sandspoutholdwhirlsthesandwhilecharging` (charge
  feedback off), `sandspoutgoggleskeepthesandout` (goggle check removed + lift removed),
  `sandspoutliftsanddisorients` (lift = v.y), `sandspoutcollapsesoffsand` (off-sand check removed),
  `sandcompactionthrowsahardenedprojectile` (no compression). Restored.

## Recording judgement (SHOWCASE_DISPLAY=:98; evidence `docs/superpowers/evidence/earth/sand_spout_*.jpg`,
`*_front.jpg` = front camera `2.4,1.6,4.6,0,1.0,0,50`)
Rounds: 1 (first cut), 2 (+VFX engine, held-at-top lift, HELD compaction), 2b (wide camera, to see the
ridden column), 3 (charge ribbons, ride pose loop) - final.
- Round 1: the spout rose under the zombie as a twisting stack and the zombie was shot far out of
  frame; during the hold NOTHING was visible (sand grains on a sand floor vanish); compaction showed
  sandstone from the start (no squeeze).
- Final, primary_tap: a ring of sand bursts out under the zombie (shockwave), a twisting funnel
  column rises with pale sand streams spiralling round it, the zombie is carried to its top and held
  there turning (different facings frame to frame), then dropped as the column collapses into grit;
  nausea swirls on it. primary_full: from the first hold ticks two pale sand streams spiral up round
  the caster's legs, reaching head height by the end of the hold (clearly visible in both cameras);
  on release the caster flings both arms overhead as the spout lifts them; they ride its top
  ~6-10 blocks up along +Z with the spiral loop playing (arms in changing spiral positions), and at
  the sand's far edge the spout slumps and sets them down by the back wall (the default camera then
  clips into that wall: a recorder framing limit). The wide-camera round showed the full twisting
  column under the rider. modifier_tap: a full-size sand block tears out in front, rises and shrinks
  into a smaller sandstone block held at the chest (the squeeze reads), is pushed at the zombie,
  hits it (impact frame, the zombie is thrown back), lands and stays as a sandstone block with a
  dust burst. Shake is not visible in stills.
- Pose: front view - upright, light, legs nearly straight and close (no horse), arms describing
  big circles out to the sides and over the head; the compaction closes the circle into a squeeze
  and a push. Reads as "not Hung Gar" as the spec asks.
- Still weak / not verified in images: footing (look down) is GameTest only (the director cannot
  look down); camera shake cannot be seen in stills; the spout's slab stack is blocky up close; the
  ribbons read pale/whitish rather than sand-coloured (additive rendering).

## Re-recorded after the recorder camera fix (dev aaea13af) - final evidence
Re-recorded (default + front camera) on the merged tree. With billboards facing the camera the hold
is now strongly visible: a whirl of sand grains and dust spirals round the caster from the first
hold ticks, thickening and rising to above the head by the end of the hold, with the pale ribbon
streams inside it; the release flings the arms up as the spout rises; the ridden spout trails
grains; the tap spout's column throws grains off as it turns. JPEGs replaced.
GameTests made position-independent (LANE_RULES): every Sand Spout test walls and roofs its arena in
barrier and removes stray mobs; the ride test uses charge 0.6 (a 7.6-block spout) so the ride stays
under the roof.

## Ridden column fix (controller review of sand_spout_primary_full_front.jpg)
Cause: the recorder camera is caster-relative and the rider stands 7+ blocks up, so the old frames cut
the column off ~2 blocks below the feet (only the top slabs were in frame); on top of that the column was
a thin pillar (0.6-0.8 wide) with two small orbiting clumps, so even the visible part read as stacked
blocks. Height, culling box and sync were checked and are correct (height synced via entity data each
tick, culling box expanded by the height). No server-side value changed, so no new GameTest.
Fix (visuals only): `SandSpoutRenderer` draws every 0.5-block layer as a turning core slab ringed by 3-4
orbiting sand chunks of varying size/phase/spin, a wider funnel, a churning skirt of nine flat chunks on
the ground and six chunks spilling round the feet; `SandSpoutVfx` doubles the grain streams over the full
height (up to 16 rings), adds falling-sand spill off the top and a low grain skirt, a new `trail` (falling
sand, dust and grains left behind the travelling spout, called from the construct while it travels), and
the additive ribbons are dimmed (brightness 0.9/0.8 -> 0.3) so they no longer read white.
Judgement (images, `*_front.jpg` = camera `7,-1.5,8,0,-3,0,70`; plain = default camera): front, from the
rise (+0.73 s) to the slump (+4.3 s) a continuous twisting column of sand stands from the ground
(sand floor visible at its foot, widest there) to the rider's feet, individual chunks at different
orientations, grains streaming off its left side and above the top; the column travels across the floor
over the ride. In the default camera the ridden column's base is a heap of turning sand chunks with
grains thrown out and the rider on top (the lower column is out of that frame by design). The tap spout
and compaction takes are unchanged in kind. Still weak: the column is chunky/blocky up close rather than
fluid; the ground trail is thin grains and is hard to make out in stills; ribbons are now faint.
