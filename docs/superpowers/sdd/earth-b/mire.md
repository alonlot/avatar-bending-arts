# Mire (#7) - Plan 3B Task 11 (agent B, branch earth-b-b)

Spec row (earth spec section 3, #7): L quicksand (also a soft landing from a height), R thick mud
(sticky, slowing rather than sinking), shift mudbending (a thrown, blinding bolus). Animation:
palms down and low, fingers spread, wrists rolling in small alternating circles - the one earth form
with a wet, churning quality; legs rooted (Hung Gar family).

## What ships
| Input | Id | What it does |
|---|---|---|
| L tap | `avatarbending:mire` | aimed soil/sand patch 3x3, two deep, becomes quicksand (permanent world edit through EarthEditSession) |
| L while falling | `avatarbending:mire` | not on ground and fall distance > 3: the ground below (up to 24 down) becomes a 3x3 quicksand pool ONE block deep - the soft landing (sinking into it cancels the fall; the bender ends waist-deep) |
| L hold (charge >= 0.35) | `avatarbending:mire` | 5x5 patch two deep; the aimed ground churns visibly while held (MireCharge) |
| R | `avatarbending:mire_thick_mud` | top layer of the aimed 3x3 becomes thick mud (speed x0.35, jump x0.5, keeps its floor) |
| shift | `avatarbending:mire_mudbending` | a soil/sand block is taken out of the ground, lifted as a bolus of Mire's brown slurry (the quicksand state), pushed at the aim on the clip's beat; blinds + slows on hit, always splats (never a block) |

Blocks: `avatarbending:quicksand` (property `sandy`: pale grainy slurry from sand, brown slurry from
soil; no collision; anything inside is stuck at x0.3 and sinks; being inside cancels a fall) and
`avatarbending:thick_mud` (ThickMudBlock: squelch particles when walked through). No items, no loot.
Original animated textures from `build_scripts/earth/generate_mire_textures.py`.

Clips (`build_scripts/earth/generate_mire_clips.py`, reusing the Earth Fists rig maths):
`mire_windup` 0.5 s, `mire_churn_loop` 1.0 s loop (two full alternating wrist circles; arms half a
circle apart; body bobs), `mire_release` 1.0 s (beat 0.25 s: palms slam flat and spread, sink),
`mire_thick_mud` 1.0 s (beat 0.45 s: pressed flat and held), `mire_mudbending` 1.1 s (scoop, then a
two-handed push off a bow stance at 0.5 s = the bolus's 10-tick lift). Every clip keys head, torso,
both arms, both legs and the body drop (wide horse, 2.6-6.0 px sink).

Sounds (by name, EarthSoundCues): `earth.mire.release` (patch / thick mud / bolus launch, pitch varied
by patch size and variant), `earth.mire.loop` (the patch keeps churning; hold feedback every second,
louder as the charge grows), `earth.mire.impact` (soft landing, thick mud, bolus splat),
`earth.mire.windup` (bolus gather; low and quiet for a fizzle).

VFX: all in `MireVfx` (liquefy, churn passes after the cast, charge churn, soft-landing splash,
sinking gurgle, thick-mud slap, squelch, bolus gather/drip/splat, fizzle). The bolus's own flight
trail/hit puff is the shared EarthConstructVfx (it is a block construct carrying mud).

## Rulings
Ruling: M-1 quicksand keeps the look of its source (`sandy` block-state property, two original
  animated textures) instead of the plan's single sand-textured block - a quicksand patch in grass
  that looks like beach sand does not read as the ground softening - cost if wrong: one property.
Ruling: M-2 aim (LB-2): the creature in a 10 degree cone of the look first (the ground under it), then
  the top face the look ray hits, then the ground 5 blocks straight ahead; a level look at a target
  mires the ground under it - cost if wrong: aim feel.
Ruling: M-3 a full-Jing release widens any non-landing patch by one ring; cap raised from the plan's 60
  to 100 cells so a held full-Jing 7x7x2 (98) is bounded but not truncated - cost if wrong: tuning.
Ruling: M-4 quicksand and thick mud are added to the `bendable` tag (plan Step 2) and
  `EarthTagDataTest.everyValueIsVanillaNamespacedOrForgeGlass` allows exactly these two ids in the
  bendable file only (the test forbade any non-vanilla id) - cost if wrong: one tag line.
Ruling: M-5 quicksand stays NOT mireable (the existing EarthConversionsTest asserts it): a second Mire
  on a mired patch converts only what is still soil - cost if wrong: none.
Ruling: M-6 hold feedback is a server tick subscriber (`MireCharge`) reading the stamped charge start
  (`BenderState.chargeStart()`, CBeginChargePacket): no shared earth charge service exists yet, so
  the family keeps its own (merge-safe) - cost if wrong: fold into a shared hook later.
Ruling: M-7 the mud bolus's splat and drip are scheduled followers of the construct (MireMudbending
  follows it every tick and splats where it was last seen), so EarthBlockConstruct (shared) is not
  touched - cost if wrong: a one-tick-late splat position.
Ruling: M-8 showcase staging (ShowcaseStage, keyed by family id): a grass-over-dirt patch for every
  Mire take, and the L TAP take is the soft landing (caster on a glass perch 9 blocks up, removed 18
  ticks after staging so the caster is ~5 blocks into the fall at the tap); the L FULL take shows the
  5x5 patch under the dummy. The 3x3 ground patch is covered by GameTests only - cost if wrong: one
  more take.

Ruling: M-9 the mud bolus carries Mire's slurry (quicksand, soil or sand look) rather than vanilla mud,
  and MireVfx's wet particles use it too: vanilla mud reads near-black at showcase range (round 1) - cost
  if wrong: a state swap.
Ruling: M-10 the soft-landing pool is one block deep (normal patches two): a two-deep pool swallowed
  the landing bender whole in the recording - cost if wrong: one constant.

## Tests
- JUnit `MireDefinitionTest` (3), `EarthAnimationClipsTest` (+2: Mire's clips/beat; the churn's arms
  move in opposition with palms low).
- GameTests `MireGameTests` (11, batch `mire`): quicksand 3x3x2 + sandy look + permanence + no drops;
  hold 5x5x2; level aim at a creature; a husk sinks; soft landing (bender falling, pool under them,
  fall cancelled); quicksand catches a 7-block fall that dirt does not (real physics, control husk);
  thick mud top layer only, slow, has a floor; mudbending takes the ground, blinds + slows, splats,
  never a block; mudbending needs soil; stone left alone (both L and R); hold churn runs only on a
  Mire charge start.

### Fail-first (shown red)
- JUnit: with Mire's registration lines removed, `MireDefinitionTest` 2/3 red and
  `mireUsesItsChurnClips...` red; with the churn loop's left arm made equal to the right,
  `theMireChurnRollsTheTwoArmsInOpposition` red. Restored, regenerated.
- GameTests, one run with six simultaneous mutations (2026-11-30 19:48), exactly six red:
  `mireholdshowsthechurnwhilecharging` (MireCharge always false), `mireaimedlevelatacreature...` (cone
  branch removed), `mireleavesstonealone` (mireable check removed), `miremudbendingblindsandsplatters`
  (no `.mud()`), `mirequicksandswallowswhoeverstandsonit` and `mirequicksandcatchesafallthatdirtdoesnot`
  (quicksand given a full collision box). The explicit `resetFallDistance()` removal alone did NOT
  turn `mireSoftLandingForAFallingBender` red: vanilla `Entity.makeStuckInBlock` also resets the fall
  distance, so the soft landing is guarded by the stuck call and by the physics test above.

## Recording judgement (SHOWCASE_DISPLAY=:98, 2026-11-30; evidence `docs/superpowers/evidence/earth/mire_*.jpg`)
Four recording rounds (default camera) plus one front-camera round (`SHOWCASE_CAMERA=2.2,1.5,4.2,0,0.95,0,48`,
`*_caster_front.jpg`) to judge the legs, which the default side camera hides.
- Round 1 findings: the hold churn was barely visible (a few specks); the mud bolus was a near-black
  vanilla-mud cube that read as stone; the soft-landing perch was removed by a fixed delay that fired
  before the capture, so the take recorded an ordinary tap (the caster had already landed); thick mud
  read almost black.
- Fixes: denser charge churn (six circling streams, heaving centre, inner ring); bolus and all wet
  particles use Mire's own brown slurry; thick mud texture lightened to a wet brown; the perch now drops
  on the first tick of the capture (lockstep turning on); the landing pool is ONE block deep (round 3
  showed a two-deep pool swallowing the bender completely, which is not a soft landing).
- Final takes, what the images show: primary_full - during the 36-tick hold brown clods visibly swirl
  and tighten around the zombie; on release a 5x5 churned brown patch opens under both the zombie and
  the husk and both sink, the zombie to the chest by +2 s. primary_tap (soft landing) - the caster falls
  from 9 blocks, a 3x3 quicksand pool opens under them mid-fall, they drop in and stand waist-deep. modifier_tap
  (thick mud) - a 3x3 dark-brown mud patch slaps up under the zombie with clods; the zombie stands on it
  (no sinking). shift_tap (mudbending) - a hole opens in the grass in front of the caster, a brown
  slurry block rises to chest height, is pushed on the clip's beat, strikes the zombie (impact frame),
  bursts into brown splats; blindness swirls appear on the zombie, which is knocked back about 3 blocks.
- Pose: front view shows a wide A-frame horse stance held through windup, churn and release (legs keyed
  and rooted), head bowed to the ground, hands low in front; consecutive frames show the two arms at
  different heights (the alternating circle); the release spreads the arms wider and sinks. Mudbending
  shows the scoop, then a bow-stance two-handed push. From the side camera the hunched torso and low
  hands read; the leg spread does not (camera limitation, not the clip).
- Still weak: the wrist circles are small at this camera distance (they read as a gentle alternating bob,
  not a clear circle); the bolus knockback (vanilla's 0.4 from the hurt call) is stronger than a mud
  splat implies; the hold churn is drawn on the ground at the aim only, not at the bender's hands.

## Verification (final tree)
`./gradlew test` 1594 tests, 0 failures (BUILD SUCCESSFUL); `./gradlew runGameTestServer`
"All 667 required tests passed :)" (656 before + 11 Mire), no `failed!` lines (fire flake not seen).

## Rework after the lane-earth-b merge (Earth Fists template 84c66f0) and the controller's pose review
Controller review of round 4: arms hung near the hips, the body barely sank, the release snapped
back at +0.9 s, the mudbending scoop was unclear. Changes:
- Clips regenerated on the new template rig (`horse(knee=..., back=...)`: forward-angled splayed legs,
  body drop): churn hold pitch -62 (hands forward over the ground), arms rolled out 22 (elbows out),
  alternating forearm circles of +-20 deg pitch / +-16 deg roll plus a 1 px forward-back shoulder
  shift, knees -20, body drop 5.5-6.1 px in the hold, head bowed 30. Release 1.5 s: palms slammed
  flat at 0.25 s and held pressing down to 0.85 s, one slow last circle, slow rise to 1.5 s; thick
  mud 1.5 s (pressed and held to 1.1 s); mudbending 1.5 s: deep crouch with both hands at the ground
  (0.25 s, 11 px drop), two-hand lift to the chest (0.45), bow-stance push (0.6), held to 1.05.
- Hold feedback now runs through the shared `EarthAbility.chargingTick` (EarthChargeTicker);
  MireCharge is a plain helper (its own tick subscriber removed).
- Mudbending uses the HELD construct: the bolus is carried from the hole to chest height over the
  12-tick scoop (scale 0.5 -> 0.8) and launched on the push beat at the creature looked at (`aimAt`).
Ruling: M-11 the clip test's release-length bound is widened from 0.8-1.2 s to 0.8-1.5 s so a release
  can hold its follow-through before a slow recovery (controller review) - cost if wrong: none.
Ruling: M-12 the churn test's "palms low" band moves to pitch -90..-30 (forward over the ground)
  from -70..-10 - cost if wrong: none.

Final recording (round 6, default + front camera; JPEGs replaced): front view - a deep A-frame
horse with the body clearly dropped, both hands forward and low over the ground, the two arms at
visibly different heights frame to frame through the hold; at release both palms press down and
stay down (+0.3 to +0.93 s), a last slow circle (+1.15), upright by +1.57. Side view - bent-knee
crouch, hands reaching forward, head bowed toward the patch. Mudbending - a deep crouch with both
hands at the ground, the slurry bolus scooped up to the chest in front, a bow-stance push, the bolus
hits the zombie (impact) and splats; blindness on the zombie. Gameplay sheets unchanged in substance
(5x5 patch under both dummies, soft landing waist-deep, thick mud patch).

## Re-recorded after the recorder camera fix (dev aaea13af; LANE_RULES) - final evidence
All Mire takes re-recorded (default + front camera) on the merged tree (lane-earth-b db107165: the
camera fix, the engine's per-variant release clips). With billboards now facing the camera the
particles read as proper clods: during the hold brown and grass clods swirl and tighten round the
zombie, a ring of grass grit pulses at the caster's feet; the release opens the 5x5 brown patch and
both dummies sink; mudbending shows the crouch, the scoop, the slurry bolus pushed into the zombie and
a brown splat with blindness swirls. JPEGs replaced.
GameTests made position-independent (LANE_RULES): every Mire test walls and roofs its arena in
barrier above the ground and removes stray mobs; the fall test now drops six blocks.

## Final verification (tree 70379dff, after merging lane-earth-b db107165)
`./gradlew test`: 1974 tests, 0 failures. `./gradlew runGameTestServer` (854 tests): batches `mire` (11)
and `sand_spout` (10) all pass; 3 failures, none in these families: `BadgermoleGameTests.calmWearsOff`
("pacification is timed", known on dev), `SlabShacklesGameTests.slabShacklesEarthSinkingForcesTheTargetDown`
("nothing drops", agent A's family, reproduced in two consecutive runs here), and
`placedIceMeltsBackInAHotBiome` (water, "ice placed in air must melt back to air"). Earlier runs on this
branch also saw `FlyingBisonGameTests.aDrivenBisonTakesOff...` and once
`EarthConstructGameTests.earthConstructLandsAsARealBlock` ("landing must not drop anything") fail.
None were edited.
