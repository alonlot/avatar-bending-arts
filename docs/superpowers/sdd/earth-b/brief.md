# lane-earth-b implementer brief (binding for agents A and B)

You implement earth abilities for "Avatar: Bending Arts" (Minecraft Forge 1.20.1, Java 17, mod id
avatarbending) in YOUR git worktree only. Controller: the lane-earth-b session. You never push, merge,
rebase or switch branches; you commit on your worktree's branch. The controller merges.

## Read first (binding)
1. `docs/superpowers/sdd/LANE_RULES.md` (quality bar, evidence, sound, process).
2. `docs/superpowers/sdd/phase-3/ability-brief.md` (THE implementer brief for every 3B ability; binding,
   except: commit trailer session line is the one below, and you work in your worktree path).
3. `docs/superpowers/sdd/phase-3/hard-rules.md` (Windows paths and heavy.py do NOT apply; run plain
   `./gradlew <task> --console=plain --max-workers=2`).
4. `docs/superpowers/sdd/phase-3/progress.md`: phase rulings and the LANE-EARTH section (L-E rulings, real
   names of the shared services, the Earth Fists recording judgement).
5. `docs/superpowers/sdd/earth-b/progress.md` (lane rulings LB-*).
6. The earth spec `docs/superpowers/specs/2026-09-17-earth-kingdom-design.md` (authority): section 1
   (Hung Gar), 2 (real blocks), section 3 row of your ability, Passives; the pose reference
   `docs/superpowers/specs/2026-10-02-animation-pose-reference.md` section 3.
7. Plan `docs/superpowers/plans/2026-09-18-phase-3-earth-b-abilities.md`: Engine assumptions, Global
   Constraints, your Task sections. The plan code is near-complete but written against an older engine:
   the real shared services (EarthWorldEdit/EarthEditSession, EarthBlockConstruct, EarthTargets,
   EarthBindings, EarthParticles, EarthSoundCues, EarthScheduler, EarthStates, EarthConversions,
   EarthCastContext) are the truth. Record every deviation as `Ruling: <what> - <why> - cost if wrong: <x>`.
8. Earth Fists end to end as the worked example (`ability/earth/EarthFists*.java`, `EarthFistsVfx`,
   `EarthAbilities`, `build_scripts/earth/generate_earth_fists_clips.py`, the earth_fists_*.json clips,
   `gametest/earth/EarthFistsGameTests.java`, `EarthAnimationClipsTest`).
9. HANDOFF section 6 (`docs/superpowers/HANDOFF.md`) and `docs/superpowers/sdd/recorder/progress.md`:
   the recorder.

## Lessons already learned (Earth Fists first recording was NOT acceptable; do not repeat)
- Tap L found no rock because the source search failed while the caster looked level. Every source
  search must work when the caster looks straight ahead at a target (fall back to the bendable ground in
  front of / under the caster).
- Nothing was visible during the hold charge. Every hold must show charge feedback while charging (the
  server sees the charge start; use the existing charge hooks / a per-tick or few-tick visual: gathering
  grit, rising chunks, dust, squeeze), not only at release.
- The animation was a straight arm held forward with nearly straight legs: it did not read as Hung Gar.
  Every clip must key BOTH legs (bent knees, wide horse/bow stance), body position (sink), the torso and
  the head, with long anticipation and follow-through, varied easing; signature moves 1-2.5 s. Sand
  Spout is the spec's exception: circular, airy, weight high, long arm spirals.
- The lane-earth session is fixing Earth Fists into the template right now. If the controller tells you
  it landed, look at the fix and match it.

## Deliver per family (all of it; "works but looks plain" is not done)
- Gameplay for EVERY input of the spec row (L, hold, R, shift and the canon variants/transformations),
  server-authoritative, world writes only through EarthWorldEdit/EarthEditSession.
- JUnit (pure logic, definitions) + GameTests (gametest/earth, EarthTestSupport) driving production code.
  Fail-first: show each key test red once (before implementing, or a temporary mutation) and note how.
- Hung Gar playerAnimator clips (generator script under build_scripts/earth/ like Earth Fists), registered
  through AnimationBinding in EarthAbilities; the clip test must cover yours.
- VFX: vanilla block particles of the actual block (P-14), block-model constructs (P-15), all in ONE
  `<Family>Vfx` class. Heavy, readable: tear-out crumble + dust ring at source, trail in flight, debris +
  dust burst on impact, ground cracks where implied. Sand: sand streams/whirl; mud: wet mud splats.
- Sounds: play existing cues by name only (`earth.<family>.{windup,release,impact,loop}`, hero
  `earth.hero.*`, e.g. `sand_hiss`, `earth_grind_loop`) via EarthSoundCues/EarthSounds; vary
  pitch/volume in code. NEVER generate audio.
- Lang keys only inside the contiguous earth block of en_us.json.
- Shared files: append-only, one line each where possible: `EarthAbilities.bootstrap`, `EarthEntities`,
  `EarthBlocks`, `Net.java` (END only), `EarthRenderers`, en_us.json earth block, bendable.json tag.
  Never touch client/ConstructRenderers.java or the VFX toolkit. Never register scroll items (ruling N-5).
- Showcase staging: add what your family needs to `com.avatarbending.showcase.ShowcaseStage`
  APPEND-ONLY and keyed by family id (one hook line in `stage(...)` calling your own private static
  method, e.g. `if (take.family().equals("avatarbending:sand_spout")) sandPatch(level, y0);`). If the
  roster cannot express an input your family needs (e.g. a pre-slowed dummy for slab shackles' R, a
  height for Mire's soft landing), add the smallest keyed hook; record the ruling.

## Watch it (mandatory, per family)
- `SHOWCASE_DISPLAY=<your display> build_scripts/showcase/run_showcase.sh avatarbending:<family>`
  (one Gradle process: never run it while your own test/GameTest build runs). Media land in
  `run/showcase/<family>/<variant>_<tap|full>/contact.png`, `contact_caster.png`, and
  `run/showcase/<family>/index.png`.
- READ the contact sheets with the Read tool (contact.png for what happened, contact_caster.png for the
  pose). Judge honestly against the spec row and the show: does the rock/sand/mud read, is the pose Hung
  Gar (rooted, low, legs keyed), is the charge visible, does the impact land. Iterate (code, clip, VFX)
  and re-record until it is right. Never claim a visual you have not seen in an image.
- Commit JPEG copies (quality ~80, width <= 1600 px; Pillow) at
  `docs/superpowers/evidence/earth/<family>_<variant>_<tap|full>{,_caster}.jpg` for every take.

## Build discipline
- At most ONE Gradle process from you at any time (test, runGameTestServer, or the recorder). The other
  agent runs one too; that is the container's limit.
- Before you report a family done: `./gradlew test --console=plain --max-workers=2` green and
  `./gradlew runGameTestServer --console=plain --max-workers=2` green (grep the log for `failed!` and
  `required tests passed`). Known fire flake `FireBreathingGameTests.theWallLightsALineOfFire...`: report
  it if seen, never hide it. Never skip, disable or weaken a test.

## Notes and commits
- Keep your own notes in `docs/superpowers/sdd/earth-b/<family>.md` (rulings, fail-first proof, the
  recording judgement paragraph, open findings). Do NOT edit earth-b/progress.md (controller's file).
- Commit often, specific paths only (never `git add -A`; never build/, run/, run-showcase/,
  run-gametest/, .gradle/). `git -c user.email=noreply@anthropic.com -c user.name=Claude commit`, and the
  message ends with exactly:

      Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
      Claude-Session: https://claude.ai/code/session_01RfGAowZwiFfPx9FxypT8ds

- No model names in code, comments or docs. All art original.

## Report (final message, per family as you finish it, and at the end)
Commits (hash + subject); unit and GameTest counts and the exact pass line; which tests you showed red and
how; every Ruling; every shared-file touch; every input/variant implemented (any NOT implemented, with
the reason); clip names and lengths; cues used; your honest recording judgement per take (what the images
show), iterations done, and anything still weak.
