# Earth ability implementer brief (lane-earth, binding for every 3B ability task)

You implement ONE task of Plan 3B (`docs/superpowers/plans/2026-09-18-phase-3-earth-b-abilities.md`) in the
git worktree the controller names. Work only there. Do not push, merge, rebase or switch branches.

## Read first
1. `docs/superpowers/sdd/LANE_RULES.md` (quality bar, process).
2. `docs/superpowers/sdd/phase-3/hard-rules.md` (binding, except: Windows paths and `heavy.py` do not apply; run
   plain `./gradlew <task> --console=plain --max-workers=2`; do not dispatch sub-agents).
3. `docs/superpowers/sdd/phase-3/progress.md`: phase rulings P-1..P-32, the LANE-EARTH section (rulings L-E*),
   and the notes of Tasks 3-5 (real names of the shared services).
4. The plan: "Engine assumptions", "Global Constraints", "File Structure", then YOUR task section. The plan holds
   near-complete code, written against an older engine. Verify every API against the real code (the shared earth
   services from Tasks 2-5 are the truth, not the plan text) and the jars; adapt; record each deviation as
   `Ruling: <what> - <why> - cost if wrong: <x>`.
5. `docs/superpowers/specs/2026-09-17-earth-kingdom-design.md` (authority): section 3 row of your ability (canon,
   inputs, animation reference) and the Passives table; `docs/superpowers/specs/2026-10-02-animation-pose-reference.md`
   section 3 (earth stills).
6. Look at Earth Fists (Task 4) as the worked example of an earth ability end to end: gameplay class, variants,
   `EarthAbilities` registration line, animation clips + binding, VFX class, sounds, GameTests.

## Deliver, for EVERY input the spec row lists (L, hold, R, shift, and the canon variants/transformations)
- Gameplay, server-authoritative, world writes ONLY through `EarthWorldEdit` / `EarthEditSession`.
- JUnit for pure logic (core/earth), GameTests (gametest/earth, `EarthTestSupport`) driving real production code.
  Show each key test red once (before implementing, or a temporary mutation) and say how.
- Animation: Hung Gar playerAnimator clips in `src/main/resources/assets/avatarbending/player_animation/`
  (format: see the earth_fists_*.json clips), registered through the `AnimationBinding` like Earth Fists. Rooted
  horse/bow stances, heavy stomps, low powerful strikes; KEY THE HEAD AND BOTH LEGS (and torso/body position to
  sink the stance); long anticipation and follow-through; signature moves 1-2.5 s; varied easings. Exceptions the
  spec names (Sand Spout: circular, airy; Rock Gloves: upright Dai Li stillness; Seismic Sense: stillness) follow
  the spec. Every clip the binding names must exist and parse (the clip test from Task 4 must cover yours).
- VFX: vanilla block particles of the actual block (P-14) and block-model constructs (P-15). Make it heavy and
  readable: tear-out crumble + dust ring at the source, dust trail in flight, debris chips and a dust burst on
  impact, cracks/fissure lines on the ground where the spec implies them. Keep each ability's visuals in ONE class
  (`<Ability>Vfx`) so the VFX toolkit can re-skin it later.
- Sound (this lane owns the earth sound catalog): play cues by name only through `EarthSoundCues` / `EarthSounds.play`. Files already exist for
  `earth.<family>.{windup,release,impact,loop}`, `earth.metalbending.cable_zip/cable_crack`,
  `earth.seismic_sense.ping` and the hero aliases `earth.hero.{earth_release,earthquake_thud,seismic_pulse,
  metal_groan_ping,earth_grind_loop,sand_hiss}`. Do NOT generate audio. Vary pitch/volume per variant in code.
- Lang keys in `en_us.json` inside the contiguous earth block only.
- Items or blocks from Plans 3C/3D (gate block, chute pad, war hammer, sandbender helmet, cable spool, meteorite
  ingot): lane-earth-world and lane-earth-gear are PAUSED and their items/blocks are on dev, so they are in your
  base. Use them by the fixed names in `docs/superpowers/sdd/phase-3/interfaces.md` (grep `registry/Earth*.java`
  for the real field names). Do not create new item/block registrations unless the controller says so.

## Recording (every ability)
`build_scripts/showcase/run_showcase.sh <ability id>` (see `docs/superpowers/sdd/recorder/progress.md`; headless:
`Xvfb :99 -screen 0 1280x720x24 &`, DISPLAY=:99, LIBGL_ALWAYS_SOFTWARE=1, GALLIUM_DRIVER=llvmpipe). A recording is
a Gradle client run: never at the same time as another Gradle process. READ each contact sheet with your image
tool and describe honestly what it shows. Commit the sheets as JPEG (quality ~80, width <= 1600 px) at
`docs/superpowers/evidence/earth/<ability>.jpg`. At most 3 record-judge-fix rounds per ability.

## Shared files (merge-friendly only)
`en_us.json` (earth block), `ability/earth/EarthAbilities.java` (one line per ability), `registry/Earth*.java`
(append), `network/Net.java` (append at END only), `client/earth/EarthRenderers.java` (append). Never touch
`client/ConstructRenderers.java` or the VFX toolkit. Report every shared-file touch.

## Build and test
At most ONE Gradle process at a time (only one implementer runs at a time).
- Unit: `./gradlew test --console=plain --max-workers=2`.
- GameTests: `./gradlew runGameTestServer --console=plain --max-workers=2` (~14 min; grep the log for `failed!`
  and `required tests passed`). Both must be green at the end. Known fire flake:
  `FireBreathingGameTests.theWallLightsALineOfFire...` - report it if seen, never hide it. Never skip, disable or
  weaken a test.

## Commit
Specific paths only (never `git add -A`; never build/, run/, run-gametest/, .gradle/). Use
`git -c user.email=noreply@anthropic.com -c user.name=Claude commit`, and end the message with exactly:

    Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
    Claude-Session: https://claude.ai/code/session_01RfGAowwPK4eKWXq9GEejBW

No model names in code, comments or docs. All art and audio original.

## Report (final message)
Commits (hash + subject); unit and GameTest counts; which tests you showed red and how; every Ruling; every
shared-file touch; every input/variant implemented (and any NOT implemented, with the reason); clip names and
lengths; sound cues used; what you could not verify (never claim visual quality you have not seen in an image); open concerns.
