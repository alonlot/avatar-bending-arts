# Water ability implementer preamble (lane-water, binding on every Plan 2D Task 8-18 implementer)

Repo: Minecraft Forge 1.20.1 mod "Avatar: Bending Arts" (Java 17 toolchain, mod id avatarbending,
package com.avatarbending). You work in the git worktree and branch your brief names; never push;
never touch another worktree.

## Read first
1. docs/superpowers/sdd/LANE_RULES.md (binding).
2. docs/superpowers/specs/2026-09-17-water-tribes-design.md section 2 (authority: your families'
   rows, all inputs L / hold L / R / shift, deviations D1-D12) and 2.1 passives.
3. docs/superpowers/plans/2026-09-18-phase-2-water-d-abilities.md: "Global Constraints",
   "Task 1 reconciliation (authoritative)", the "Amendment (Task 7)" list under Task 8 (the REAL
   WaterConstruct API), and YOUR task(s) in full. The plan has complete code; it was written against
   an older engine, so verify every engine name against the real source before using it and adapt.
   Where the plan and the spec disagree, the spec wins; where the plan and the real code disagree,
   the real code wins. Record each such adaptation as a one-line "Ruling: X - cost if wrong: Y".
4. docs/superpowers/sdd/phase-2/progress.md (rulings; "Fix batch (lane-water)" section) and
   docs/superpowers/sdd/integration/progress.md (R-INT-3..6: gate denials, usesCharge, GameTest
   plots are UNDER terrain -> use AbilityGameTestSupport.relYAboveSurface for sky/space,
   WaterBatchHygiene restores time/weather).
5. The finished water code under ability/water, entity/water, core/water, gametest/water.

## Changes to the plan (binding; they override the plan text)
- Ruling P-2 is superseded: animations ARE wired, but by the controller. A separate lane authors
  all clips + `ability/water/WaterAnimations` (catalog id -> clip set + strike seconds). Do not
  write clips or touch Abilities.ANIMATIONS. In each family class Javadoc keep the spec animation
  reference.
- Sound: call `WaterSoundCues.playFamily(level, at, "<family_root>", "<phase>", volume)` for every
  beat: "windup" when the cast begins/draws, "release" when the water leaves, "impact" on a hit,
  "loop" for sustained constructs (every ~40 ticks or as the loop length suits). R-press freezes
  ALSO play `WaterSoundCues.Cue.ICE_FREEZE` (spec 7: the freeze is audible on every R press).
  Per-family cue ids are being generated in a parallel sound lane; until merged they fall back.
- Visuals: keep each family's VFX in ONE place (a `<Family>Vfx` helper or the construct's
  `vfxSpec()`), built on `WaterVfx`, so the VFX engine lane can re-skin it. Make it rich now: a
  stream is a dense continuous ribbon of droplets along the path (not a few sparse particles),
  a held mass is a dense swirling sphere, ice has frost/shard bursts, impacts splash with spray.
  Use the ramps WATER, ICE, VAPOR, HEALING, BLOOD. Respect particle budgets (sample along paths).
- Variants and transformations are REAL mechanics, exactly as the spec rows say (e.g. water shield
  R really places a standing ice wall made of ice blocks that melts on the D2 timer; the octopus
  form really has six independently striking tendrils; bloodbending only at full moon and only if
  the server config allows it).
- Every ability: gameplay + JUnit for pure math (put math in a pure sibling class, no Minecraft
  imports, per the plan's purity rule) + GameTests through AbilityCaster.tryCast covering root,
  R and shift variants, the phase-change rule where it applies, and at least one refusal (no
  source / eclipse / bound arms as relevant). Show each new key test RED first (temporarily break,
  record the failing line, restore).
- Register the family in WaterAbilities.build() (one line each), entity types in
  registry/WaterEntities (append), renderers in client/water/WaterConstructRenderers (append),
  en_us.json keys only inside the existing contiguous water block (never reorder others).
  These shared water files will be merged by the controller; keep edits append-style and minimal.

## Build
- Run Gradle ONLY through the shared lock: `/home/user/gradle_shared.sh ./gradlew <task> --console=plain`
  (at most two builds run in this container; waiting for the lock is normal). Use
  `test --tests '<pattern>'` for focused runs; the full `test` and `runGameTestServer` must be green
  before you report done. Known fire flake: FireBreathingGameTests.theWallLightsALineOfFire... -
  report it, never hide it. Never skip, disable or weaken a test.
- GameTest batches that change time/weather/config restore them (@AfterBatch, R-INT-6).

## Commits
Small logical commits, `git add` explicit paths, messages end with exactly:
    Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
    Claude-Session: https://claude.ai/code/session_01RfGAoss6j41nGm6be5g2Gn
No model names in code, comments or docs.

## Report (your final reply)
Commits; ids implemented; unit + GameTest counts (full runs); red-first evidence per key test;
rulings; what you could NOT verify (nobody has watched it in game unless you ran the recorder);
the exact shared-file edits (WaterAbilities, WaterEntities, renderers, en_us, any engine file).
