# Lane fire-polish: progress

Branch `lane-fire` (from origin/dev). Owner: fire animations, deferred fire items (Ran/Shaw rite,
awakening / dancing_dragon.complete cues, ran_shaw_roar), fire shouts, the FireBreathing flake.
Not owned: client/vfx/*, ConstructRenderers, particle textures, shaders (vfx-engine lane).

## Resume point
- 2026-12-02 (seventh fire session). Group 1 DONE: merged origin/dev (3 mechanical conflicts:
  whenPlotHeld kept lane-fire's sequence step with exception handling, ShowcaseStage kept
  buildArena(level, y0, true) plus dev's lava world rules, ShowcaseRosterTest kept both tests);
  reviewed and merged lane-fire-wip-blowtorch-test (902d39ce: flicker pulses use playFollowUp, the
  cast still sends exactly one counted cast-time effect) and lane-fire-wip-disc-speed (48950f5d:
  DISC_SPEED 1.5; sheet read: disc clear @25, @26.33, @28.67, PASS kept; minor: loose flame puffs
  beside the caster @25-28). Gate on e4fb9e6f: ./gradlew test green, runGameTestServer
  "All 1564 required tests passed" (creature flake not seen). READY sent.
  Group 2: nothing to do, final-review/fire.md is 30 PASS / 0 WEAK / 0 FAIL.
  WIP branches lane-fire-wip-blowtorch-test and lane-fire-wip-disc-speed are merged (can be deleted).
  NEXT: no open fire final-review rows. Open minor findings are listed in fire.md rows and below.
- 2026-12-02 (sixth fire session; STOPPED by the coordinator at the owner budget, 07:2x UTC).
  NO READY was sent: lane-fire 5f50d0f5 is NOT gate-green yet.
  Source of truth: final-review/fire.md, now 30 PASS / 0 WEAK / 0 FAIL by contact sheet.
  Group 1 (all PASS): fire_breathing_wall, jet_propulsion_wall_run, lightning_redirect, jet_propulsion,
  jet_propulsion_air_walk, fire_breathing, fire_stream. Group 2 (all PASS): fire_whip_barrage,
  blazing_ring_sun_warrior, flame_shield (3 rounds), flame_shield_wall, flame_knives_blowtorch,
  fire_blade_disc, fireball_barrage_scatter (2 rounds); dragon mane texture (0697bfec, no fire.md row):
  Ran's mane reads as a fan of orange-red flame blades at rite distance, Shaw's gold; open: eyes are
  flat pale squares, blades thin edge-on.
  NEXT ON RESUME (in this order):
  1. Merge origin/lane-fire-wip-blowtorch-test (902d39ce, unreviewed): makes the blowtorch flicker
     pulses follow-up effects (ServerVfxEmitter.playFollowUp) so FlameKnivesGameTests.
     everyCastEmitsOneCastTimeEffect passes again (it fails on lane-fire since f2089822). Review the
     diff (3 files) first: the intent "one cast-time effect per cast" must hold.
  2. Merge origin/lane-fire-wip-disc-speed (48950f5d, unreviewed): DISC_SPEED back to 1.5 (ruling: no
     balance change for visuals), re-recorded fire_blade_modifier_tap.jpg; READ that sheet (the disc
     must still show for at least 2 frames before the hit).
  3. Gate: ./gradlew test + runGameTestServer in a SEPARATE worktree on a fixed commit (merging into the
     tree during a build made the earlier run ambiguous). Expected fixes in: whenPlotHeld crash
     (62764e81), blazing ring circle tests (a541bf91), flame shield wall test (11652c28), fire whip
     tests (92b23dc4). Last known full runs: 1 failure (wall test, fixed since) and, on the scatter
     branch, 5 failures = the 4 fixed since + everyCastEmitsOneCastTimeEffect (item 1).
  4. READY TO MERGE lane-fire <commit>: final-review fire WEAK rows (14) all PASS + GameTest crash fix.
  Rulings this session ("cost if wrong"):
  - Fire Breathing wall ground flames 40 ticks (was 100): the line of fire hurts for a shorter time.
  - Wall run: Slow Fall removed, braked descent with foot-jet pulses up to 40 ticks: landing feel.
  - Jet flight coast (FLIGHT_COAST_TICKS 40) keeps fall distance 0 while fast: a fall-damage exploit
    by chaining coasts.
  - Blazing Ring Sun Warrior radius 2.2 -> 2.8, the hit band follows the visible ring: catches
    creatures slightly farther out.
  - Fireball Barrage scatter places construct flames, no vanilla fire blocks: no world ignition.
  - No balance change for visuals: Flame Shield radii 1.6/1.5 kept, Fire Blade disc speed 1.5 kept.
  GameTest crash ROOT CAUSE fixed (90f4fcf0): AbilityGameTestSupport.whenPlotHeld ran test bodies from
  an onEachTick callback; bodies schedule runAfterDelay/onEachTick into the same Object2LongOpenHashMap
  that GameTestInfo.tickInternal iterates -> "wrapped is null" NPE (confirmed with javap). Now a
  sequence step. Rule for all tests: never schedule from inside a timed callback; strike-beat tests
  cast with AbilityCaster.tryCast (the shared cast() runs DelayedCasts at once). No runtime guard yet.
  Open findings (minor): loose flame puffs near the wall-run wall; redirect body-path arc too thin to
  see on sheets; fist jets not distinct; black square specks above the blowtorch iron plate (known
  particle issue); flame shield thin band; scatter fist flash @21-32.
  Note: most sub-agent commits carry "Co-Authored-By: Claude Sonnet 5.5" (true: written by sonnet
  sub-agents); not rewritten because they were already pushed.
- 2026-12-01 (fifth fire session, final-review fixes; stopped at the coordinator's budget wrap-up).
  Source of truth: docs/superpowers/sdd/final-review/fire.md (rows updated with "was ..." and commits).
  DONE Group 1 (all 4 FAIL rows): fire_breathing_smoke PASS (11d21dd0), leg_forms_fire_bomb PASS
  (42e0d00a + test timing fix 5b93c63a: the shared cast() helper runs DelayedCasts at once, so the
  "nothing hurt at the leap" check casts with AbilityCaster.tryCast), jet_propulsion_wall_run WEAK
  (4b26ad74, 3 rounds, cap), lightning_redirect WEAK (b51dff4f, 3 rounds, cap; new LightningStage
  hurler + body-path arc).
  DONE Group 2 (part): flame_charge PASS (d1841bf8; ruling: the vanilla entity-burn overlay on a hit mob
  is allowed, only vanilla fire BLOCKS are banned; burn time kept at 4 s, 945ba1c0), flame_shield_sphere
  PASS (b6107b33; new take profile step_out). fire_breathing_wall still WEAK (dd117860: no vanilla fire,
  construct-owned ground flames; round 2 was stopped by the wrap-up: its worktree had uncommitted WIP).
  Totals now: 16 PASS / 14 WEAK / 0 FAIL.
  Ruling: Fire Breathing wall ground flames hurt at 0.25 of the wall damage per pulse for 100 ticks -
  cost if wrong: balance of the wall line (tune in FireBreathCurve.WALL_FLAME_*).
  NEXT: fire_breathing_wall round 2 (continuous upright band at 60-70 % of the way, hold 0.5 s, ground
  flames ~40 ticks); then the other WEAK rows in fire.md (common: 0.15 s tap anticipation, apply the
  Fire Whip DelayedCasts strike beat family by family, starting with Fire Stream and Whip Barrage).
  Open over-cap findings: wall run jets show only ~0.4 s and the Slow Fall tail has no flame; redirect
  in/out directions not distinguishable at recorder distance (needs a 3/4 front camera), absorb flash
  covers the caster ~0.2 s; smokescreen leaves one thin grey column ~1.5 s.
  Smokescreen flake ROOT CAUSE fixed (3290000e + 9464c22b): the husk keeps live nearest-player /
  hurt-by target goals with a random interval, so it could re-acquire the caster after a cloud scan
  and before the test's check. Now FireBreathingEvents cancels LivingChangeTargetEvent for a mob the
  cloud hides the caster from (FireBreathConstruct.hides), and the scan's pre-filter also takes a mob
  that only has the caster as its last attacker (the veto had hidden such a mob from the filter).
  New GameTest aMobInTheSmokescreenCanNeverTakeTheCasterAsItsTarget. Both smokescreen tests green in
  the last runs.
  Earth item-count fix (9faddeec): EarthTestSupport.itemEntities counts only the plot interior (seen:
  a neighbour plot's stray rail 0.125 past the edge). Dev had the same dust-step test fix.
  Flakes seen in the final runs (not fire code unless said): (a) one GameTest server crash, NPE in
  GameTestInfo.tickInternal line 94 (Object2LongOpenHashMap iterator, "wrapped is null") at the start
  of batch firebreathing:1: a timed callback that adds a timed event while the map is iterated; no
  nested runAfterDelay found in FireBreathingGameTests; not reproduced in the 2 runs after it
  (log kept only in the session scratchpad). (b) water holdLisAWaveLikeBlastThatShovesAndDrenches
  Neighbours failed once ("the wave drenches the creature beside it too"). (c) earthFistsAbandoned
  HoldDropsTheRock failed in sub-agent runs (neighbour-plot items, see above).
- 2026-12-01 (fourth fire session). Merged origin/dev (d29f4414). DONE items 2, 3, 5. Coordinator
  open list is now EMPTY except the over-cap findings below. NEXT SESSION: ask the coordinator for the
  next family; candidates: OPEN item 1 leftovers (dragon head textures), charged Fire Fists cock-back
  (weakest beat, item 4), item 6 (Air Walk float, tests only).
  DONE item 5 (c416cfa1, f611108f): FireBreathing "construct missing" flake. Root cause (inferred,
  not reproduced): a breath spawned into a plot chunk that is not entity-accessible is hidden from
  getEntitiesOfClass although addFreshEntity succeeded (plots straddle chunk borders; same class as
  the air fix 45405f49). Fix: AbilityGameTestSupport.holdPlotChunksLoaded / whenPlotHeld (region
  ticket, 5-tick settle, counted with onEachTick: nested runAfterDelay crashed GameTestInfo) on all
  15 breath-query tests, assertions unchanged (one timeout 60 -> 70 for the wait). Regression test
  aBreathInAnUnheldChunkIsInvisibleToQueriesAndAHeldPlotShowsItsBreaths pins the mechanism only.
  Open: AirShieldGameTests keeps its own copy of the helper; earth seismicSenseFeelsThroughWalls
  failed once (likely the same plot-chunk class, not fire code).
  DONE item 2 Blazing Ring (88939b0c, 7a5c2915; 2 rounds): sparse two-tongue ground flames, no pink
  (the big soft emitters were the halo), burst kept off the caster (caster readable every tick in
  blazing_ring_primary_tap_beat.jpg), scorch now visible: new DecalKind.CHAR (wire id 4) soft dark
  blot with a 1.5 s ember rim (the old decal was never drawn: y + 0.02 put it inside air).
  DONE item 3 Flame Knives (88939b0c, 7a5c2915, dbc299b4; 3 rounds): crescent drawn 1.8x (hit arc
  unchanged), 7 ticks; Heat Touch take on its own profile wall_touch (side camera ~70 deg); heat
  shows ON the block face: DecalKind.HEAT (wire id 5), alpha layers orange -> red over 2 s, embers.
  Judgement (flame_knives_heat_touch.jpg): PASS: orange disc with a yellow core at the hand, orange-red
  by +0.8 s, dull red by +1.2 s, gone at 2 s; caster fully readable. Over cap (minor): the disc is a
  clean flat oval, reads a little like a sticker in its dull-red phase; no irregular edge.
  NOTE for merge: DecalKind wire ids 4 (CHAR) and 5 (HEAT) are in the shared VFX toolkit; check for
  clashes if another lane adds decal kinds.
- 2026-12-01 (third fire session). Merged origin/dev 84c0f56f. Coordinator order: item 4, 1, 2, 3, 5.
  DONE item 4 (db6c492b code, 646da13a evidence): 0.3 s Northern Shaolin cock-back on charged Fire
  Fists (strike 0.4 s), Lightning (0.4 s) and Blazing Ring (0.45 s); server effects on the strike tick
  via DelayedCasts. Lightning redirect and Sun Warrior circle stay instant (guard / not a strike).
  Judgement (evidence/fire/*_beat.jpg, per-tick strips): ring and lightning read clearly (crouch and
  chamber, arm over head then point; effect after the pose). Charged fists weakest: the cock is mostly
  a body turn with low arms; flash one tick after palms out. JUnit 2402/2402, GameTests 1379/1379.
  DONE item 1 (2d54a739, 3 record rounds): dragon heads re-shaped (lofted skull, open jaw, slit
  eyes, brow, long swept horns, 7-blade fan mane, waving whiskers; Shaw mane gold). Strict judgement
  (evidence/fire/ran_shaw_rite_frame.jpg, ran_shaw_head_close.jpg): PASS on recognition (two serpent
  dragons, red and blue, clearly visible circling the offerer); heads now have a silhouette, horns
  and mane read, Ran's blob gone. OPEN (over cap): mane blades show a wicker cross-hatch texture;
  horns read as grey ridged drill bits; eyes are flat squares; one of Ran's whiskers hangs as a
  straight yellow line to the floor (looks like a defect); Ran's head features still hard to separate.
  GameTests after item 1: 1378/1379, only failure = the known dev water failure
  StreamAndBulletGameTests.holdLIsAWaveLikeBlast... (passed in the item 4 run; not fire code).
  New coordinator rule (strict judging): Blazing Ring FAILS "effects must not hide the caster": the
  ring hides the caster fully at +10..+11 and partly to +15 (blazing_ring_primary_tap_beat.jpg). Fix in
  item 2 with the lingering-flame density.
  READY reported for group 1 (items 4 + 1). NEXT SESSION: items 2 + 3 (group 2), then item 5.
- 2026-12-01 (second fire session, token-efficient mode). lane-fire merged origin/dev 05b154b5.
  DONE this block (Sonnet coding, Opus review of every contact sheet):
  - Fire Whip (2 rounds): thick orange-red rope arcing forward to the target, 0.4 s cock-back on the
    release clip (strikeSeconds 0.4, lash spawned on the strike), visible crack at the tip, toolkit
    sprites at the hands. Commits 85c9df0c, 826648ac, 47227a29.
  - Blazing Ring (2 rounds): no vanilla fire blocks; ring-owned BlazingRingFlamesConstruct ground
    flames (100 ticks, burn creatures in them); burst no longer washes out the caster. e52a4ba6.
  - Flame Knives (3 rounds): orange-red diagonal crescent replaces the square card; ember sprites;
    Heat Touch take uses the wall_ahead stage. e52a4ba6, cd308943.
  Note: VfxRamp gained wire ids 24-27 (WHIP_*); shared toolkit file, watch for id clashes on merge.
  OPEN, in order (max 3 record rounds per ability):
  1. Dragon head (lofted): at rite distance eyes/mane do not read, Ran's head lumpy (over the cap).
  2. Blazing Ring: lingering flames are dense with a pinkish halo; scorch decal not visible.
  3. Flame Knives: crescent small at recorder distance; Heat Touch glow mostly hidden behind the
     caster (camera side); a take aimed so the contact point faces the camera is needed.
  4. Tap windups of other signature moves are still 2 ticks (same finding as the whip): consider the
     whip's strike-beat pattern for Fire Fists charged / Lightning / Blazing Ring.
  5. FireBreathing construct-missing flake: diagnostics in place (firstBreath()); root cause unknown.
  6. Air Walk float: pinned by tests only. 7. Flame Shield neutral pose while burning (by ruling).
  GameTests: air airScattersSnowLayers... failed 2x: a RAIL item from earth ChuteLiftPadGameTests
  landed in the neighbouring plot (proven by an item dump). Fixed: 4503f34a (chute test removes its
  rails without a drop), 842cab2b (air test checks only its own volume). Then green twice in a row:
  1282/1282. Flakes seen once each, not diagnosed: earth rockcolumndegradesunderconstructsonly and
  slabshacklesearthsinkingforcesthetargetdown ("nothing drops", probably the same neighbour-item
  class), air theshieldsendsanotherbenderscurrentaway.
  READY TO MERGE reported for this block. NEXT SESSION: start at OPEN item 1 (or 4 if the head stays
  over the cap).
- PAUSED (coordinator order, 2026-11-30 ~22:20). lane-fire = 0ed092ea + this note; merged in dev up
  to 5a8436b4 (0ed092ea is docs only: the roster review).
  DONE: all 13 families + holds + charged Fire Fists + rite + dragon tube/glow + flakes (wall fire,
  flame charge) + variant release fix + roster review with VFX findings sent.
  IN FLIGHT (sub-agents stopped by the pause; WIP pushed, UNREVIEWED, UNVERIFIED):
  - origin/lane-fire-wip-dragon-head (4818698c): rounder lofted dragon head in SunDragonRenderer
    + re-recorded evidence jpgs. Unknown whether it compiles or how it looks.
  - origin/lane-fire-wip-generator-flake (abaefef4): e66107a6 = generator loop-flag check (committed
    by the agent, probably finished); abaefef4 = WIP diagnostics in FireBreathingGameTests and
    BendingConstruct for the "construct missing after an accepted cast" flake.
  NEXT STEP on RESUME: start ONE sonnet reviewer per WIP branch: build it (gradle_slot.sh test),
  read its diff, for the head re-record scene:ran_shaw and judge the image; for the generator run
  python3 build_scripts/fire_anim/build_fire_clips.py --check and its self-test; for the flake run
  runGameTestServer 3x. Merge into lane-fire only what passes; then report to the coordinator.
- STATUS (20:47): Fire Fists strike/launch timing + charged double-palm clip (a8b0923), Jet airborne
  hold (e444e00), Ran and Shaw recorder scene + rite flame-check fix + dragon renderer (689cffa),
  Flame Charge dash flake fix (770473e) merged; merged origin/dev (135 commits). JUnit 1816/1816;
  GameTests: 801/801 twice; one earlier run had 1 failure:
  FireBreathingGameTests.theSustainedEffectStopsWhenTheBreathExpiresOrItsOwnerLeaves "Index 0 out
  of bounds for length 0" = breathsOf(...).get(0) right after an ACCEPTED cast found no construct.
  Not diagnosed (not reproduced in 2 reruns). Waiting on the construct's age would not help: the
  construct was missing outright. Suspect a spawn into a not-yet-loaded test plot chunk. Open.
- STATUS (19:33): all 13 families merged (sub-agent branches + Lightning) and recorded in game;
  merged origin/dev 2383e40; JUnit 1633/1633, GameTests 645/645 (an earlier run: 631/631). The
  wall-fire test passed in both runs; two green runs do not prove the flake gone, keep watching.
  Milestone reported READY TO MERGE. Remaining work = "Open findings" at the end.
- Foundation committed: clip generator `build_scripts/fire_anim/` (rig.py, build_fire_clips.py,
  render_clips.py box-model contact sheets, gradle_slot.sh lock), `AdditiveHeadModifier`,
  `FireClipStyleTest` (style oracle), Lightning family redone (LightningClipTest updated).
- Sounds committed (69b8a1e): 4 ElevenLabs world cues (ran_shaw_roar, ran_shaw_rainbow_fire,
  awakening, dancing_dragon_complete; 70 credits, each once, manifest merged: 48 cues / 443 credits
  total); `awakening` and `dancing_dragon.complete` play them instead of layered vanilla. 4 Fish Audio
  kiai shouts (one per signature move, one voice), `FireShouts` on the VOICE channel.
- Flake: the netherrack-floor fix (69b8a1e) was WRONG: the test still failed on netherrack, and
  vanilla burnout cannot explain a miss 7 ticks after the cast (fire's first scheduled tick is 30+
  ticks away). Now the check is keyed to the breaths' own age (both >= FRONT_TICKS + 3) instead of
  the test tick count, stone floor restored; the failure message now prints the wall's age so a
  recurrence is diagnosable. Hypothesis (unproven): a construct in a fresh test plot starts ticking
  late. Verify by repeated GameTest runs.
- Rite GameTests (4) and the altar template test PASSED in the first full GameTest run (19:01).
  FireLoopGameTests' delayed-layer test used `awakening` (3 layers) as its fixture; moved to
  `eternal_flame.feed` (2 + 1 delayed), same proof.
- Ran and Shaw rite written: `DragonOfferingAltarBlock` (placed by generate_sun_warrior_ruins.py at
  the bridge centre), `RanShawRite` + `RanShawChoreography`, `SunDragonEntity` + `SunDragonRenderer`
  (box-built serpent, client trail), RanShawRiteGameTests, RanShawChoreographyTest, altar template test.
- Animation families: 4 sub-agents in worktrees (fists/stream/barrage; knives/blade/whip/shield;
  ring/legs/charge; breathing/jet). Merge their commits, then full test + GameTests + evidence.

## Rulings
- Ruling: head keys are an OFFSET added to the look direction (`AdditiveHeadModifier`, first
  modifier of the bending layer), not an absolute pose. Cost if wrong: during a clip the head
  would ignore mouse look (frozen head on long charge loops).
- Ruling: all fire clips are generated from Python pose modules; hand edits to the JSON are lost on
  the next generation. Cost if wrong: one more tool to learn; gain: shoulder offsets, sole height
  and seams are correct by construction.
- Ruling: long anticipation lives in the WINDUP (it plays while the server charges), never before
  the strike in a RELEASE: the server resolves damage at cast time and the client VFX is delayed
  only by STRIKE_SECONDS. Releases snap to the strike in 2-4 ticks, then a long follow-through.
- Ruling: overshoot eases (Back/Elastic/Bounce) are never used on legs/body (the generator swaps
  them to easeOutCubic): an overshoot would push a sole through the ground between keys.
- Ruling (Lightning): the release now POINTS the lead arm down the bolt's line (the lane brief's
  "finger-point") in FA-7's side lunge, instead of FA-7's arm raised straight up.

- Ruling (rite): the offering is judged when the breath begins (tick 200): blessed if the offerer
  still carries a burning Eternal Flame within 4 blocks of the altar. Blessed: the flame is consumed,
  Fire Resistance 5 min, Regeneration II 30 s, a persistent `avatarbending:ran_shaw_blessed` mark
  (no ability unlock: canon's reward is understanding, and Master tier already comes from the
  Dancing Dragon). Rejected: set on fire 4 s. Cost if wrong: a balance tweak in RanShawRite only.
- Ruling (rite): dragons are scripted entities (no AI, never saved); a restart mid-rite ends it with
  no outcome and the flame kept. Cost if wrong: a player loses nothing.
- Ruling (shouts): Fish Audio balance is small and shared (coordinator), so 4 shouts in ONE generic
  voice (a public model with a generic name, not a character or celebrity clone). Players mute them
  with the vanilla Voice/Speech slider. The first request failed 401 "Token expired" before the new
  key reached the proxy; it cost nothing and is not in the manifest.
- Ruling (sound test): `ran_shaw_rainbow_fire` is 4.0 s; FireSoundAssetsTest allows 4.1 s for the
  `ran_shaw_*` world cues only (still far from needing streaming).

## Evidence
- No recorder branch yet (checked origin at start). Box-model sheets from render_clips.py are the
  interim check; they re-implement the loader's rig math, they are not the game's renderer.

### Lightning (recorded in game, 2026-11-30 19:14; evidence/fire/lightning_*.jpg)
Before: the windup is one arm swinging up and forward, the release is a small side step, the head
never moves. After pass 1: the circular sweep (out, overhead, crossing down) and the point with the
rear arm flung back both read, but the stance barely showed from the recorder camera and the head
motion was invisible. So pass 2 raised every amplitude: stance roll to +-24..32 plus leg pitch in the
lunge, torso yaw 45-50, head offsets 15-28. Pass 2 judgement: the inhale (head tipping back with the
arms overhead) and the lunge, with one long line from the rear hand to the pointing hand reached 3 ticks
after release, read at a glance; the recoil is visible. Still weak: the hold's horse stance is hard to see
from the rear 3/4 camera, and the redirect stance moves only the head and torso while the crossed guard is
held, as the test requires (the recording ends before the 2.5 s recovery). Lesson sent to all
sub-agents: values that look right in render_clips.py read as about half as strong in game.

### All 13 families, recorded in game (2026-11-30 19:10-19:26; evidence/fire/<family>_<take>.jpg)
Before (old clips, all 37 takes recorded on origin/recorder, sheets kept in the session scratchpad):
small arm-only gestures, legs nearly still, head never moving; nothing read as a stance at a glance.
After (generated clips, pass 2 sizes), caster close-up sheets, my judgement per family:
- Fire Fists: horse-stance chamber in the hold, then a deep bow stance with a full straight punch
  and a visible hip turn; recovery clean. The punch lands 5 ticks after release (STRIKE 0.2 s + about 1
  tick of packet delay) while the fireball leaves at release: the projectile visibly leads the
  fist. Open finding, not lockstep latency.
- Fire Stream: Iroh's lunge with the lead palm out, held pressure through the stream; good.
- Fireball Barrage: alternating jabs out of a bow stance with the torso whipping; reads as rapid
  jabs. It can look busy at 3 ticks per jab.
- Flame Knives: deep lunge with a straight knife hand; short and sharp. Good.
- Fire Blade: deep lunge, both arms up for the crescent, then the stop; good.
- Fire Whip: wound back in a bow stance through the hold, then the lash; good, though the arc reads
  better in video than in the sheet.
- Flame Shield: crossed forearms and a forward lean in the windup and hold read; after release the
  caster stands neutral while the shield burns, which is correct for the ability but plain.
- Blazing Ring (signature): low sweeping stance, arms out, the spin visible across frames; strong.
- Leg Forms: a big airborne flip arc, then a lunge landing; strong.
- Flame Charge: arrow-straight dash, lunge landing on impact; strong.
- Fire Breathing (signature): the head tips back on the inhale, then a deep lunge with the head
  driving forward on the exhale, arms quiet (zero-arm rule kept); strong.
- Jet Propulsion (signature): a deep coiled launch stance, then a horizontal flight with arms and
  legs angled back; strong. Weak: after the 2 s flight clip the caster is upright, then splayed,
  while still airborne (t83-t101).
- Lightning (signature): see above; strong after pass 2.
Overall: Northern Shaolin reads at a glance now (deep stances, snapping strikes, torso twist); the
head motion is visible on the big beats only. The rigid rig (no knees/elbows) makes deep stances
look like A-frames; that is a rig limit, not fixable in clips.

## Open findings
- Fire Fists strike timing: FIXED. STRIKE_SECONDS is now 0.1 s (2 ticks, easeOutExpo) and the
  server spawns the fireball on that same tick (FireFists.LAUNCH_DELAY_TICKS via
  server/DelayedCasts; chi, cooldown and charge still settle in the cast tick). Recorder after
  (fire_fists_primary_tap/full.jpg): fist fully extended about 2.3 ticks after release; the
  fireball's flight glow first shows about 3 ticks after its server spawn (tap: spawn t15, glow
  t18; full: spawn t49, glow t52), so in game the fist is now out slightly BEFORE the fireball is
  visible and stays out while it appears. Remaining gap is the flight VFX's start latency
  (NoopRenderer + anchored flight spec): a vfx-engine item, not the clip.
- Fire Fists charged double-palm thrust: DONE. fire_fists_charged_release (generated, same seams),
  picked by the SERVER: CUseAbilityPacket broadcasts the new AnimationPhase.CHARGED_RELEASE when
  AnimationBinding.releasePhase(id, serverCharge) says so (threshold FireFistsCurve.FULL_CHARGE,
  the charged blast sound's), so caster and bystanders play the same clip.
- (resolved, e444e00) Jet Propulsion airborne hold: at release tick 28 the client chains a looping
  `jet_propulsion_flight_hold` while the caster is airborne, then `jet_propulsion_flight_land` on
  touchdown (primitive/AirborneHoldTracker, pure and unit tested; cap 200 ticks). Seen in game
  (evidence/fire/jet_propulsion_primary_full.jpg): flight pose held t47-t107, clean landing t113.
  Still open: Air Walk can also end its clip in the air (40-tick slow-fall tail); one more hold
  registration would cover it.
- Generator: should flag a chain's loop clip built without loop=True (two agents hit it).
- Sub-agent poses between keys can dip a foot about 1-1.4 px below ground (Sun Warrior release
  start, Blazing release at 0.8 s); every key pose is grounded.
- (resolved) The Ran and Shaw rite now has a recorder scene: `scene:ran_shaw`
  (showcase/FireScenes + one-line hooks in ShowcaseRoster, ShowcaseStage, ShowcaseDirector). Run it
  with SHOWCASE_CAMERA="10,7,-12,0,2.5,0,70" for a wide view. See the judgement below.

### Ran and Shaw rite, recorded (2026-11-30 19:55-20:05; evidence/fire/ran_shaw_rite*.jpg)
Take 1 found a REAL BUG that the GameTests missed: the rite never started, because
`Inventory.contains(ItemStack)` also compares NBT and a carried Eternal Flame always has a
Temperature tag once it has ticked (GameTest players never tick). Fixed (check by item), and the
GameTest flame now carries the tag. Take 2: the dragons flew the choreography, but the body followed
52 ticks of path, so each was a 40-block ribbon. Fixed: body segments spaced by distance (26 x 0.45
blocks). Take 3: a caterpillar look (body as thick as the head, eyes on every face). Fixed: a thinner
tapering body, a 2x head with side eyes, brow ridges, swept horns, mane and whiskers.
Judgement on take 4: two long serpentine Eastern dragons, red Ran and blue Shaw, rise, circle and
weave around the offerer, then coil in close and wrap them in a spiral of many-coloured fire, then
leave; reads as the rite. Weak: the box-built body shows dense scale noise up close; the coil during
the breath bunches the body near the offerer; in the arena they rise through the floor (in the
ruins they rise from the caves); no wing-like silhouette details beyond fins (true to the show).

### Dragon polish (coordinator review: "bodies look like brick segments"), recorded 21:00-21:20
The body is now ONE continuous tube mesh (10 sides, radial normals, parallel-transported frames so it
does not twist) through the distance-spaced trail points, wrapped in a 64x32 texture of overlapping
fish-scale plates with a gradient belly band underneath that flows along the body (1.4 blocks per
repeat). The head uses small fish-scale plates; a mane fringe sweeps back behind the head; fins stand
on the ridge. A soft glow (camera-facing additive sprites, the falloff baked into RGB because the
additive type ignores alpha; both windings so culling cannot drop it): Ran warm orange, Shaw cyan.
Judgement (evidence/fire/ran_shaw_rite*.jpg): reads as smooth, scaled, glowing serpent dragons;
much better than the bricks. Still weak: the head is boxy next to the round body; the glow is
modest in full daylight (vanilla has no bloom; the vfx-engine bloom can lift it when merged).
### Air Walk hold (767b683, sub-agent)
Hold + landing clips registered on the air-walk release (hand-off tick 40, cap 160), and an early
touchdown before the hand-off now plays the landing at once. In game the take lands on the stage
mobs at about tick 42, so the hold itself is pinned by tests only; the early landing is seen in game.

### Re-recorded 2026-11-30 21:35 after merging dev (recorder camera rotation fix + vfx-engine looks)
All 37 fire takes re-recorded; the caster close-up sheets in evidence/fire/ replaced. Spot check
(lightning, blazing ring, fire breathing, fire fists, wide sheets): poses unchanged, effects now
face the camera (bolt, cone, fireball read correctly).

### Full fire roster review on dev looks (2026-11-30 22:05; run/showcase index sheets, 37 takes)
Animation (my lane): every family's release pose reads at a glance from the wide camera too (bow
lunges in fists/stream/barrage/knives/blade/whip, the low spin of blazing ring, the flip and dropkick,
the arrow dash, the breath lunge, the jet launch and flight, the lightning point and redirect guard).
No animation regression from the VFX re-skin. Weak spots, not fixed: Flame Shield returns to neutral
while the placed shield still burns (acceptable: the bender has let go); the 2-tick tap takes show
little windup by design.
VFX findings (sent to the coordinator, vfx-engine lane):
- Black opaque square specks (ash/smoke sprites drawn without alpha?) in many takes: sun warrior,
  leg forms and flame charge windups, fire-bomb and blazing-ring aftermath, inside the flame-shield
  sphere, breath smoke windup. Some appear in WINDUP frames before any cast, so part of it may be
  particles left over from the previous take (recorder does not clear particles between takes).
- Blazing Ring primary: vanilla block fire from the ignited ring dominates the frame; the kick's own
  expanding ring barely reads.
- Fire Whip: the lash is a straight beam; spec wants a big arc from the shoulder ending in a crack.
- Flame Knives: the slash flame is tiny at the recorder distance; Heat Touch shows no visible heat
  on its target.
- Lightning tap take: grey smoke clouds in the windup frames (left over from the breath-smoke take).

### 2026-12-01 (resume, token-efficient mode)
- VFX batch merged (0c8d7e58): F-15 fixed; Fire Whip arc + crack; bigger Blazing Ring (8 ground
  cells); Knives crescent + Heat Touch glow (block glow unseen in game); fire emitters use the soft
  smoke sprite. Ruling: the agent's GLOBAL vanilla LARGE_SMOKE override was reverted (it changed
  vanilla smoke for the whole game). Cost if wrong: ground-fire smoke stays vanilla-dark.
- Recorder clears particles at each take (ShowcaseDirector.clearLeftovers; verified on the
  lightning tap windup). Generator loop-flag check + self-test merged. FireBreathing flake: rich
  failure diagnostics only (firstBreath(); BendingConstruct logs a refused addFreshEntity); root
  cause not found, did not reproduce in 3 runs.
- Dragon head (lofted): merged; judgement: rounder and joined to the body, horns visible, but at
  rite distance eyes/mane do not read and Ran's head looks lumpy. Over the 3-round cap: open finding.
- F-14 REPRODUCED: the dragon glow (RenderType.eyes) renders as black rectangles since the VFX
  toolkit merge, on the old renderer too. Sonnet agent on it.

## Fire Whip look pass (2026-12-01)
Ruling: the release clip has its own 0.4 s cock-back (strikeSeconds 0.4 for the root, server spawns the lash on the strike via DelayedCasts; barrage unchanged at 0 - cost if wrong: a barrage with no anticipation beat). Lash is a three-ribbon rope (body, wider outer layer starting behind the fist, wobbling licks), belly of the drawn arc moved to mid-lash and capped in height, crack enlarged (flash, glow orb, ring, spark burst, starburst; smaller per tip for the barrage), all default flame-sprite emitters at hands/along the lash replaced with ember/spark glow sprites. Evidence: docs/superpowers/evidence/fire/fire_whip_{primary_tap,primary_full,modifier_tap}.jpg. Judgement: in the recordings the lash leaves the hand, arcs forward over and out to the target with an orange halo and yellow-white core, and a large white-yellow flash plus sparks shows at the tip; the core still reads more yellow than red and the rope could be thicker. Open: tune the rope colour/width further if the lane wants more red.
Round 2 (colour only): rope layers use dedicated single-hue ramps WHIP_BODY #FF6A1A, WHIP_OUTER #D8300F (brightness 1.3, solid), WHIP_LICKS red-orange and a WHIP_CORE ribbon a quarter of the body width on the first two thirds; blue fire keeps its ramp. Recording reads orange-red with a thin pale core.

## Blazing Ring / Flame Knives look pass (2026-12-01)
Ruling: Blazing Ring places NO vanilla fire blocks; its ground fire is a ring-owned construct that
burns creatures standing in it (cost if wrong: the ring no longer ignites the world).
Judgement (evidence/fire/blazing_ring_primary_tap.jpg): caster readable inside the orange-red burst
at 0.3 s; afterwards upright orange-red toolkit flame tongues linger ~5 s, no vanilla fire or dark
smoke. Too dense and a pinkish outer halo; scorch decal not seen.
Judgement (evidence/fire/flame_knives_primary_tap.jpg): a clear orange-red crescent with a hot edge
for ~5 ticks in front of the hand; reads as a fire blade, but small at recorder distance.

### Dragon head pass 2 (2026-12-01)
Head rebuilt for readability: lofted skull/snout kept, lower jaw opens wider, big pale-gold eyes with dark slit pupils,
brow ridges, two long tapering horns (longer than the head, back and up), a fan of 7 flat mane blades flaring wider than
the neck, two long waving whiskers. Tube-mane tufts and fins near the neck removed (they made Ran lumpy). Shaw's mane colour
changed to gold so it contrasts with the sky. Glow rendered correctly in all 3 recordings (no black rectangles seen).
