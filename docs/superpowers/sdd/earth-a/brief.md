# Earth A implementer brief (lane-earth-a, binding for each family implementer)

You implement ONE earth ability family of Plan 3B, with EVERY input, variant and transformation the earth
spec row lists, to the full quality bar, and you record it and judge it from real images. You work in the git
worktree the controller names, on its branch. Commit there. Do not push, merge, rebase or switch branches.
Do not dispatch sub-agents. Do not stop to ask: rule on ambiguity (`Ruling: <what> - <why> - cost if wrong: <x>`)
and continue. Work until the family is done; do not stop at a plan.

## Read first (binding)
1. `docs/superpowers/sdd/phase-3/ability-brief.md` - the earth ability brief. All of it binds you, with these
   overrides: commit trailer `Claude-Session: https://claude.ai/code/session_01RfGAosTkYgHNCHpG1viZWx`;
   one Gradle process at a time from you (another implementer runs in parallel; the recorder counts as one).
2. `docs/superpowers/sdd/LANE_RULES.md` (quality bar, evidence), `docs/superpowers/HANDOFF.md` sections 1 and 6.
3. `docs/superpowers/sdd/phase-3/progress.md` LANE-EARTH section (rulings L-E*, the Earth Fists recording verdict).
4. Your task section of `docs/superpowers/plans/2026-09-18-phase-3-earth-b-abilities.md` (near-complete code for
   an older engine: verify every API against the real code; the shared earth services are the truth).
5. Earth spec `docs/superpowers/specs/2026-09-17-earth-kingdom-design.md`: section 3 row of your ability, Passives,
   section 8 (sound); pose reference `docs/superpowers/specs/2026-10-02-animation-pose-reference.md` section 3.
6. The worked example: `ability/earth/EarthFists*.java`, `EarthAbilities`, `entity/earth/EarthBlockConstruct`
   (modes RISE/FLY/FALL/SHIELD/ATTACHED/BOMB/PLATFORM/CONVERGE already exist), `world/earth/*` services
   (`EarthWorldEdit`/`EarthEditSession` take/remove/place/convert/raise/move; `EarthTargets`; `EarthParticles`;
   `EarthScheduler` for effects that travel over ticks; `EarthPulses.deliver`; `EarthCastContext.release/range`;
   `EarthSoundCues`), `gametest/earth/EarthFistsGameTests` + `EarthTestSupport`.

## Lessons from the first Earth Fists recording (apply them; they are why it was rejected)
- **Source search when looking level.** The recorder's caster looks almost level (pitch 3 deg); the tap found no
  rock. Any "take earth from in front / under the target / along the ground" search must work for a level look,
  a look down and a look at a wall. Add a GameTest with the caster looking level (pitch ~3) for every input.
  The showcase now stages a bendable dirt/stone/gravel field in front of the caster (`ShowcaseStage.earthGround`).
- **Charge feedback.** Holding the key must visibly do something in the world (ground trembling, dust rising,
  cracks spreading, a slab starting to grind up). Override `EarthAbility.chargingTick(ServerPlayer, int ticksHeld)`
  on your family ROOT class (lane-earth's hook; `EarthChargeTicker` calls it every server tick while the hold lasts;
  a hold always begins on the root id; see `EarthFists`/`EarthWall` for examples). Keep its particles in your
  `<Ability>Vfx` class. Loop sound: the family's `loop` cue, sparingly (every 10-20 ticks), not every tick.
- **Animation is Hung Gar, not a stiff arm.** The rejected clip held one straight arm forward with nearly straight
  legs. Required: rooted horse or bow stance with the BODY SUNK (key the `body` bone position down 2-4 px and keep
  it down), bent knees (legs keyed, feet planted, see the water rig's faked-knee rule), torso and head keyed,
  long anticipation (a knee lift, a gather, a sink) and follow-through, varied easings, signature moves 1-2.5 s.
  Tools: `build_scripts/anim_preview/` (`json_clips.py` loads clips the way playerAnimator does;
  `water_rig.py` solves readable poses into channels with planted feet; `render_pose_strip.py`/`water_preview.py`
  draw pose strips). Write a generator `build_scripts/earth/generate_<family>_clips.py` like
  `generate_earth_fists_clips.py`, preview the strip, then record in game. Lesson from Earth Wall's recording:
  the body sink alone does not read; the FEET must be visibly wide (horse stance ~2 shoulder widths: legs rolled
  out on Z, knees out) in the caster close-up, not a narrow upright stand. The clip test
  (`EarthAnimationClipsTest`) must cover your clips.

## Recording (mandatory, per variant)
- `SHOWCASE_DISPLAY=<the display the controller gave you> build_scripts/showcase/run_showcase.sh avatarbending:<family>`
  (all variants; ~1 min per take). Output `run/showcase/<family>/<variant>_<tap|full>/contact.png`,
  `contact_caster.png`, mp4, and `run/showcase/<family>/index.png`.
- READ `contact.png` and `contact_caster.png` of every take with the Read tool. Judge honestly against the spec row
  and the show: does the rock really come out of the ground, is it heavy and readable, does dust/debris sell the
  impact, is the pose obviously Hung Gar (sunk stance, legs bent, head keyed)? Iterate (code, clip, VFX) and
  re-record until it is right. Never claim a visual you have not seen in an image.
- The default camera is front-right of the caster; if it cannot frame your effect, also record with
  `SHOWCASE_CAMERA="x,y,z,tx,ty,tz,fov"` (Earth Wall used `4.5,5.0,-4.0,-0.5,1.0,3.5,62`) and commit those
  `_high` sheets too.
- Inputs the recorder's single tap/full take cannot show (a second press, a sustained ride, a hammer equipped,
  a staircase or wall target, a gate): add a showcase profile (`ShowcaseRoster.PROFILES` - note `Map.of` holds
  at most 10 pairs; switch it to `Map.ofEntries` if needed - and a staging method in `ShowcaseStage`), append-only,
  and report it. If a transformation still cannot be recorded, say so and cover it with a GameTest.
- Commit the evidence: JPEG, quality ~80, width <= 1600 px:
  `docs/superpowers/evidence/earth/<variant_id>_<tap|full>.jpg` (contact sheet) and
  `..._caster.jpg` (pose sheet). Python Pillow is installed.

## Dependencies
- `EarthItems.WAR_HAMMER` exists (use it). `EarthBlocks.EARTHBENT_GATE` / `CHUTE_LIFT_PAD` are NOT in your base
  (they are on lane-earth-world): still call `EarthPulses.deliver(level, pos, player, <KIND>)` at the right
  moments (it is generic), and list the gate/pad GameTests as deferred; the controller adds them after merging.
- Sounds: `earth.<family>.{windup,release,impact,loop}` and `earth.hero.{earth_release,earthquake_thud,
  seismic_pulse,earth_grind_loop,...}` exist. Play by name through `EarthSoundCues`. Never generate audio.
- Scrolls: never register scroll items (ruling N-5).

## Shared files (append-only, one line each where possible; report every touch)
`EarthAbilities.bootstrap`, `registry/EarthEntities`, `network/Net.java` (END only), `client/earth/EarthRenderers`,
`en_us.json` earth block, `ShowcaseRoster`/`ShowcaseStage` (profiles only).

## Done means
`./gradlew test --console=plain --max-workers=2` and `./gradlew runGameTestServer --console=plain --max-workers=2`
green (grep the log for `failed!` and `required tests passed`; known flake
`FireBreathingGameTests.theWallLightsALineOfFire...`: report, never hide), every input recorded and judged,
evidence committed, a section for your family appended to `docs/superpowers/sdd/earth-a/progress.md`
(what exists, rulings, red-first proof, the one-paragraph visual judgement per variant, open issues).

## Report (final message, short and factual)
Commits; unit and GameTest counts; tests shown red and how; rulings; shared-file touches; every input/variant and
its state; clips + lengths; sound cues; the visual judgement per take (from images you read); what is NOT done.
