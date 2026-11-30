# SDD ledger: lane-earth-a (Earth abilities split A)

Branch `lane-earth-a` from origin/lane-earth 8bc99e9. Cloud session
https://claude.ai/code/session_01RfGAosTkYgHNCHpG1viZWx. Coordinator session_01RfGAouYW6XPdgB7P1aKzJR.
Scope: Plan 3B Task 6 Rock Column, Task 7 Earth Wall, Task 9 Earthquake Stomp, Task 12 Earth Wave, each with
every variant and transformation of the earth spec. Implementer brief: `brief.md` (this folder).

## Resume point
- Earth Wall DONE and merged (3b95c74); origin/lane-earth (Earth Fists fix, T13, dev) merged fe5a257, EA-3 applied
  (EarthCharging removed). Verified on fe5a257: unit 1766/0, GameTests 761/761. Reported READY TO MERGE.
- Running: Rock Column in `/home/user/wt-earth-a-rc` (branch `earth-a-rc`, old base: convert EarthCharging to
  `chargingTick` override at merge); Earth Wave in `/home/user/wt-earth-a-ew` (branch `earth-a-ew2`, from dc79158).
- Next: merge Rock Column, then Earthquake Stomp in wt-earth-a-rc. Open from the Earth Wall review (controller read
  earth_wall_full_high / _caster): the wall reads as real ground rising, dust and debris sell it; the pose has the
  knee lift, crossed arms and bridge, but the feet stay narrow and nearly upright - a stance-width polish round is
  owed (same lesson now in brief.md). Gate GameTest deferred (EA-1).

- After merging origin/dev (VFX toolkit) 21:00: unit 1934/0; GameTests 2 failed, both creature-lane tests
  already failing on dev (`calmwearsoff` "pacification is timed", `adrivenbisontakesoffclimbsthensinksandlands`
  "jump climbs"); no earth test failed. Owed: Earth Wall polish (wider, lower stance; toolkit camera shake on the rise).

## Shared work done by the controller
- 6e7e5b7 `ShowcaseStage.earthGround`: earth takes stage a bendable patchwork field (dirt, coarse dirt, stone,
  gravel, packed mud, two deep) from 3 behind to 13 ahead of the caster; the concrete distance marks move to
  x = -2 (caster's right, flush) because the marks on the line of fire were unbendable.
- dc425af `EarthCharging` + `EarthChargeTicker`: per-tick server callback while an earth ability is held (the
  server's own charge start), so a hold shows feedback in the world.

## Rulings
Ruling: EA-1 lane-earth-world (gate block, chute pad) is NOT merged yet: its head is a WIP structure checkpoint and
  its clean feature commit 28dac25 registers 14 scroll items that ruling N-5 forbids. Abilities call
  EarthPulses.deliver (generic); the gate/pad GameTests wait until dev (or a clean world commit) has the blocks -
  cost if wrong: those two GameTests land later.
Ruling: EA-2 charge feedback is an interface (`EarthCharging`) and a separate ticker, not a new method on
  `EarthAbility`, so lane-earth's file is untouched - cost if wrong: one adapter if lane-earth builds its own.
Ruling: EA-3 (agreed with lane-earth 19:33) lane-earth's Earth Fists fix adds the canonical
  `protected void chargingTick(ServerPlayer, int)` on EarthAbility and the one ticker. When it is merged here,
  delete `EarthCharging` and `EarthChargeTicker` (dc425af) and drop `implements EarthCharging` from the family
  roots; their public `chargingTick` overrides then bind to lane-earth's method - cost if wrong: double feedback
  per tick until removed.

## Earth Wall (Plan 3B Task 7, branch earth-a-ew) - DONE
What exists (earth spec row 3, canon earth wall / rock shield / earth shelter):
- `EarthWall` (L, hold; root, `EarthCharging`): the wall is raised with `EarthEditSession.raise` (real blocks pushed up,
  conserving, permanent) on a line across the look, 3 ahead (one short of a nearer aimed block or creature, never
  under 2), centre column first; tap 3x2, full hold 5x4 (`EarthRules.wallWidth/wallHeight`, up to 7x5 at full Jing).
  It rises on the release clip's bridge beat (`STRIKE_TICKS` 7, `EarthScheduler`), lifts anyone standing on its line
  onto its top, and offers the aimed block to `EarthPulses.deliver(.., WALL)` first (gate opens, no wall). Works
  looking level (pitch 3), looking down and with nothing aimed: the line comes from the horizontal look, not a ray.
  Hold feedback: every tick the ground along the line the wall will take trembles (grit hopping out of a seam, dust
  haze, the line widening with the hold), from tick 10 chips grind up out of the seam; `earth.earth_wall.loop`
  every 16 ticks. Sneaking (shelter coming) suppresses the line.
- `EarthWallRockShield` (R): a slab torn out of the ground ahead (or the aimed wall face) rises 2 blocks
  (`rise`, 9 ticks) and is caught as a construct in SHIELD mode (tracks the look, stops projectiles), drawn 1.4x;
  casting again while it is up (or still rising) hurls it (6 dmg x Jing, knockback, lands as a real block); the hurl
  plays the binding's MODIFIER clip one tick after the cast. Unthrown, it falls and resolves as a block at expiry.
- `EarthWallEarthShelter` (shift): a closed radius-2 dome (`ShelterShape`, 37 cells) closes ring by ring (3 rings,
  ticks 8/11/14) from earth drawn beneath the bender (2, 3, 4 under the floor, then the layer under the floor;
  nearest first), hidden voids, floor stays, never sand/gravel (a roof of them would fall).
- `EarthWallVfx`: tremor/seam/grind (charge), split seam thrown to both sides, dust curtain on both faces lingering
  3 x 2 ticks, debris raining off the top, trench grit, foot rings; shield tear-out ring, catch, hurl crack; dome
  ring grit, heave, closing double dust ring. Sounds `earth.earth_wall.{windup,release,impact,loop}` and
  `earth.hero.{earth_release,earthquake_thud}`, pitch/volume varied per variant.
- Clips (generator `build_scripts/earth/generate_earth_wall_clips.py`, water_rig solver, previews in
  `docs/superpowers/evidence/earth/anim/`): `earth_wall_windup` 0.9 s (knee lift, stamp into horse, forearms cross
  low), `earth_wall_charge_loop` 1.2 s loop (pressing down, trembling), `earth_wall_release` 1.0 s (sink lower, then
  the hard double bridge to chest at 0.35 s), `earth_wall_rock_shield` 1.3 s (low scoop, bow stance, lead palm up
  and forward, rear hand cocked at the hip), `earth_wall_rock_shield_hurl` 1.0 s (coil, cocked palm drives through
  at 0.3 s), `earth_wall_earth_shelter` 1.6 s (reach down, gather up and over the head, crouch). Body sunk
  3.3-3.6 px, legs, torso and head keyed in every clip.
- Showcase profile `rock_shield_raised` (ShowcaseRoster + ShowcaseStage.rockShieldRaised): the staging lifts the
  shield with the ability's own `lift` ~23 ticks after staging so the take shows the slab coming up, then the take's
  single press hurls it.

Rulings:
Ruling: EW-1 the wall's extra height on shallow bendable ground (raise needs a segment one deeper than the height)
  is drawn from a trench on the bender's side (the block in front of each column, then the ones under it) and stacked
  on the column - why: the showcase field is 3 bendable layers deep, a held wall would stop at 2 - cost if wrong: an
  open trench in front of tall walls on thin soil.
Ruling: EW-2 the wall rises in one journal operation, instantly, on the bridge beat; the "rise" is sold by VFX
  (seam split, curtain, debris) - stepwise raises leave a hole at the wall's foot (RaisePlan vacates the bottom of a
  re-raised column) - cost if wrong: no frame of a half-risen wall.
Ruling: EW-3 the line is cardinal (`getDirection().getClockWise()`) and stands 3 ahead, 1 short of a nearer aim
  (block or creature within 4), never under 2 - cost if wrong: a diagonal look gets an axis wall.
Ruling: EW-4 rock shield recast hurls (plan ruling), and a shield still rising counts as up - cost if wrong: one
  quick double press throws a slab that was not caught yet.
Ruling: EW-5 `EarthBlockConstruct.drawScale(float)` added (3 lines, additive) so the slab is drawn 1.4x its box;
  the hitbox is unchanged - cost if wrong: a shield that looks a little bigger than it blocks.
Ruling: EW-6 the shelter closes in 3 rings, one journal operation per ring (undo is per ring) - cost if wrong: an
  undo that takes the roof first.
Ruling: EW-7 the shelter never uses gravity blocks as sources and skips a source under one - cost if wrong: no
  dome on pure sand/gravel ground.
Ruling: EW-8 the hold feedback runs on the root while any variant key is held except sneak (the server does not see
  the R key while charging) - cost if wrong: a held R shows the wall line before the shield.

Red first (how): unit - ShelterShape `d < outer - 0.3` (theDomeIsClosed red), EarthWall.usesCharge false
(EarthWallDefinitionTest + ChargeUsageTest red), 3 red, restored. GameTests - one run with five mutations (no trench
top-up, no lift of standers, wall line along the facing, shelter places conjured state without taking, shield never
hurls): 7 Earth Wall GameTests red (risesAcross, lookingDown, heldIsTaller, shallowGroundTrench, carriesWhoever,
rockShieldHurls, shelterVoids), restored. Two harness facts found on the way: the test caster is never ticked, so its
cooldown is cleared by hand before the shield's second cast; a creature in the aim pulls the wall closer (husk moved
off-axis; new test earthWallStandsBetweenTheBenderAndANearAim).
Totals: unit 1597/0 (was 1589), GameTests 667/667 (was 656, +11).
Deferred: `earthWallOpensAnEarthbentGate` (gate block not in this base, EA-1).

Recordings (run/showcase/earth_wall, default camera; second run with SHOWCASE_CAMERA="4.5,5.0,-4.0,-0.5,1.0,3.5,62",
a high camera behind the caster's right, because a wall 3 ahead stands in the default camera's foreground):
evidence `docs/superpowers/evidence/earth/earth_wall_{tap,full,rock_shield_tap,earth_shelter_tap}{,_caster,_high}.jpg`.
- Tap: a 3 x 2 wall of the patchwork floor comes up 3 ahead ~8 ticks after release, the seam spits grit to both
  sides, dust hangs on the faces and crumbs fall off the top for ~0.4 s; real blocks, they stay. From the default
  camera the wall is seen end-on (reads as a thick pillar); the high camera shows the width. Pose: the forearms come
  up together to chest height in a sunk stance, legs apart - reads as a block, not a punch; the crossed-low
  anticipation is mostly lost on a 2-tick tap.
- Full hold: during the 1.8 s hold a grey dust haze and hopping grit spread along the wall line and thicken; on
  release a 5-wide, 4-tall wall rises with heavy debris and a trench on the caster's side (shallow staging ground,
  EW-1). The concrete distance mark at x = -2 is unbendable, so that column stays down (an honest gap in the wall's
  right end). Pose: knee lift and stamp, crossed arms held low through the charge, the double bridge on release.
  Default camera: the right end of the wall fills the foreground (occludes) - judged from the high camera.
- Rock shield (profile take): the slab tears out of the floor next to the caster and rises to hover at chest height in
  front; the press hurls it ~6 blocks into dummy 1 (knocked back), it lands and stays as a block. The hurl pose is a
  deep bow stance with the rear palm driven through - good. The staged lift itself shows no caster clip (the staging
  broadcast does not visibly play; cosmetic, recorder-only).
- Shelter: the dome closes in three visible rings (wall, shoulder, roof) of real stone/dirt from under the floor,
  stepped shape, the caster disappears inside; grit on each ring, the closing dust ring is faint. The gather and
  crouch are hidden by the dome from ~0.55 s on (the dome closes over the gather by design).
Open: dome dust ring faint; the tap loses the crossed-low anticipation; staged shield lift has no caster clip;
the default camera cannot frame a wall 3 ahead of the caster (high-camera sheets are the wall evidence).

## Rock Column (Plan 3B Task 6, branch earth-a-rc) - DONE
What exists (earth spec row 2, canon rock column / ground shift):
- `RockColumn` (L, hold; root, overrides `EarthAbility.chargingTick`). Tap: aimed creature first
  (`Targeting.raycastEntity`, works looking level), else the aimed block's face, else (level look over open ground,
  the ray reaches nothing) the ground under the aim 8 blocks out. The struck block is offered to
  `EarthPulses.deliver(.., RAISE)` first (chute pad, P-19). The edit session opens at the cast; rock constructs
  carrying the very blocks that will form the column sit in the ground and push up over ticks 4-9 (riders carried
  up), then on tick 9 (= the release clip's uppercut beat, `STRIKE_SECONDS` 0.45) the real column is raised with
  `EarthEditSession.raise` (3 tall, up to 6 with Jing; floors up, walls sideways, ceilings down), the constructs
  vanish into it and whoever stands on it is launched (3 x Jing blunt earth damage); a wall column rams along its
  axis. Loose earth (sand, gravel) over the raise's hidden void is packed (`EarthStates.compressed`) so the column
  does not pour away. Degraded (constructs_only / caps): the heave stands 12 ticks and crumbles, target still hit.
  Hold (charge >= 0.35): a stream races from 2 blocks out toward the target (or the look), one cell per 2 ticks,
  4-12 cells (always reaching an aimed target): odd cells push up one-block protrusions, even cells are ruts (the
  surface block shoved aside onto the ground beside the line, alternating sides); the target's cell and the last
  cell always push up; anyone over a cell is hit once (2 + 2 x charge, x Jing) and hopped up.
  Hold feedback (`chargingTick`): dust trembling at the feet, a crack line of grit creeping toward the aim,
  a foot ring every 8 ticks; windup cue on tick 1, loop cue every 16 ticks.
- `RockColumnGroundShift` (R): from 2 to 10 blocks ahead, one cell per tick after a 5-tick lead, the surface block
  of the line really slides one block to the bender's right (onto its neighbour: a trench on the line, a ridge
  beside it); anyone within 1.3 of the line is carried one block right with their ground (when there is room),
  thrown right (1.1 x Jing, 0.42 up), nauseated 4 s and slowed 2 s; the ground under them slides too.
- `RockColumnVfx`: tremor, tear-out crumble + dust ring, debris flaking off the rise, double dust ring + plume when
  it stands, struck chips, pulse, rut furrow grit, charge tremor/crack line, palm-sweep grit, sideways shove of
  grit per slid cell, thrown dust; VFX toolkit camera shake when the column stands (0.18 + 0.06/block) and per
  shoved target (0.16), sent after the cast tick so it never restarts the release clip. Rock = real blocks and
  block-model constructs; dust = vanilla block particles.
- Sounds: `earth.rock_column.{windup,release,impact,loop}` (+ `earth.hero.earth_release` at full Jing), by name,
  pitch/volume varied (column release pitch rises with height, stream impacts every other cell, pitch by distance).
- Clips (generator `build_scripts/earth/generate_rock_column_clips.py`, water_rig solver, previews in
  `docs/superpowers/evidence/earth/anim/rock_column_*.jpg`): `rock_column_windup` 0.6 s (knee lift, stamp into a
  deep left-lead bow), `rock_column_charge_loop` 1.2 s loop (palm presses down over the ground, sinking further),
  `rock_column_release` 1.1 s (sink, fist to the floor, uppercut straight overhead at 0.45 s, chest open, left fist at
  the hip - EA-6), `rock_column_stream` 1.5 s (stepping advance into a right-lead bow, palm pressing down and
  forward; the root's CHARGED_RELEASE clip, threshold 0.35), `rock_column_ground_shift` 1.0 s (horse stance, palm
  cocked at the left hip sweeps flat across at hip height, beat 0.35 s). Feet ~2 shoulder widths apart (bow
  -5.8/+6.2 px, horse +-7 px), body sunk 3.2-4.5 px, legs, torso and head keyed everywhere.
- Showcase profile `earth_deep` (ShowcaseRoster for rock_column + ground shift; `ShowcaseStage.earthDeep`): refills
  the field's columns below the 2-deep earth field down to the world floor, so a 3-block column is possible on
  the superflat stage (it also restores voids a previous raise left).

Rulings:
Ruling: RC-1 the column is seen rising through phantom constructs carrying the column's own blocks (moved by
  `EarthScheduler`), the real raise happens on the beat in one operation - why: a stepwise raise leaves a hole at the
  foot (EW-2) and an instant raise reads as a pop - cost if wrong: for 5 ticks the floor still shows under the rock.
Ruling: RC-2 the edit session opens at the cast and is closed by the delayed raise/stream/sweep - why: the cast's
  world-edit mode and caps must govern the delayed edits (a constructs_only cast never writes later) - cost if wrong:
  a session open across ticks (closed by a scheduled task; nothing written before it, so a server stop leaks nothing).
Ruling: RC-3 looking level with nothing in reach, the column rises under the aim 8 blocks out - cost if wrong: a
  level look raises a column where the player did not point exactly.
Ruling: RC-4 "ruts" are real: every other stream cell's surface block is shoved aside (alternating sides), the rest
  push up as protrusions - cost if wrong: a slightly bumpier field after a stream.
Ruling: RC-5 ground shift slides a 1-wide strip 2-10 ahead plus the cell under each shoved target, and carries the
  target with its ground (teleport 1 right onto the slid block) - why: a ridge beside a shoved mob otherwise stops the
  shove - cost if wrong: a 1-block teleport on the shove.
Ruling: RC-6 loose earth in a raised column (or a rut's shoved block) with nothing under it is packed (gravel to
  stone) - cost if wrong: a gravel column's bottom block turns to stone.
Ruling: RC-7 ground shift's shove goes to the bender's right (palm sweeps left to right) - cost if wrong: mirror.
Ruling: RC-8 the stream's clip is the root's CHARGED_RELEASE clip (dev's `registerChargedRelease`) - replaced an
  earlier animation-only binding + delayed broadcast once dev had the engine fix.

Red first (how): unit - `RockColumn.register` commented out: RockColumnDefinitionTest (2), EarthAnimationClipsTest
(init), HintLangTest, AbilityLangTest red; restored. GameTests - one run with five mutations (wall face ignored ->
always UP; every stream step at delay 1; column raised at tick 1; ground-shift move removed): 8 Rock Column GameTests
red (wall, ceiling, rising-before-beat, raises-under-target, stream races, stream reaches target, shift slides, shift
sweeps outward); restored. Packing removed: rockColumnOfLooseGravelStands red (gravel poured into the void); restored.
Totals now: unit 1959/0; GameTests 957, 956 passed, 1 failed = `calmwearsoff` (already failing on dev, not earth;
`bloodbendingServerFlagRefusesEvenAtFullMoon` flaked in 4 of ~10 earlier runs, water, `ForgeConfigSpec.set`).
13 Rock Column GameTests (every input also cast at pitch 3). Deferred: `rockColumnAtAChutePadLaunchesTheCart`
(chute pad not in this base, EA-1; the ability already offers the block to `EarthPulses.deliver`).

Recordings (run/showcase/rock_column, after the dev merge with the recorder camera fix; default camera and the high
camera `SHOWCASE_CAMERA="4.5,5.0,-4.0,-0.5,1.0,3.5,62"`): evidence
`docs/superpowers/evidence/earth/rock_column_{tap,full,ground_shift_tap}{,_caster,_high,_high_caster}.jpg`.
- Tap: dummy 1 (7 ahead, caster looking level) rides a rock pushing out of the patchwork floor, then a 3-block
  column (dirt top, stone under) stands and throws it well above the frame; a heavy spray of grit and dust at the
  base and off the top for ~0.4 s; the column stays. Pose: deep wide bow stance, body sunk, head down over the
  crouch, then the head comes up with the uppercut; the overhead fist reads only partly from both cameras (it
  passes behind the head from the front-right and is foreshortened from above) - the stance and sink read clearly.
- Full hold: during the 1.8 s hold grit hops along a crack line toward dummy 1 and dust trembles at the feet
  (clearly visible in the close-up); on release a zig-zag of one-block protrusions and shoved-aside lumps races out
  to the dummies, dummies 1 and 3 thrown up. Pose: knee lift and stamp, low pressing palm through the charge, the
  stepping advance on release.
- Ground shift: the strip slides near to far over ~0.4 s, leaving a trench on the line and a ridge to the right
  (high camera shows it best); dummy 1 is carried and thrown right with nausea. Pose: horse stance, palm sweeping
  across at hip height out to the right side. The sideways dust shove is faint; from the default camera the effect
  reads more as a ridge rising than as the ground sliding.
Open: overhead fist only partly readable on camera; ground-shift dust shove faint; wall/ceiling/level-open-ground
columns are GameTest-only (the stage always puts a dummy in the aim); the chute pad GameTest waits for 3C.
