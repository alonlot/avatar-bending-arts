# Mire (#7) - Plan 3B Task 11 (agent B, branch earth-b-b)

Spec row (earth spec section 3, #7): L quicksand (also a soft landing from a height), R thick mud
(sticky, slowing rather than sinking), shift mudbending (a thrown, blinding bolus). Animation:
palms down and low, fingers spread, wrists rolling in small alternating circles - the one earth form
with a wet, churning quality; legs rooted (Hung Gar family).

## What ships
| Input | Id | What it does |
|---|---|---|
| L tap | `avatarbending:mire` | aimed soil/sand patch 3x3, two deep, becomes quicksand (permanent world edit through EarthEditSession) |
| L while falling | `avatarbending:mire` | not on ground and fall distance > 3: the ground below (up to 24 down) becomes a 3x3 quicksand pool - the soft landing |
| L hold (charge >= 0.35) | `avatarbending:mire` | 5x5 patch two deep; the aimed ground churns visibly while held (MireCharge) |
| R | `avatarbending:mire_thick_mud` | top layer of the aimed 3x3 becomes thick mud (speed x0.35, jump x0.5, keeps its floor) |
| shift | `avatarbending:mire_mudbending` | a soil/sand block is taken out of the ground, lifted as a mud bolus, pushed at the aim on the clip's beat; blinds + slows on hit, always splats (never a block) |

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

## Tests
- JUnit `MireDefinitionTest` (3), `EarthAnimationClipsTest` (+2: Mire's clips/beat; the churn's arms
  move in opposition with palms low).
- GameTests `MireGameTests` (12, batch `mire`): quicksand 3x3x2 + sandy look + permanence + no drops;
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
