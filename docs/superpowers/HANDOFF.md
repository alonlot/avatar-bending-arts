# Handoff — state of the mod and what comes next (2026-11-30)

Read this first when picking the project up in a new session. It summarises a full audit of every
branch, the owner's quality bar, and the agreed plan. The per-phase SDD progress notes (resume
points, open review findings, rulings) are tracked under `docs/superpowers/sdd/` on each branch.
Those notes were written on Windows and mention paths like `C:/Users/alonl/avatar_wt/...` — those
are local worktrees and do not exist elsewhere; map them to the branch of the same name.

## 1. The owner's quality bar (non-negotiable)

- Every element has **many abilities, each with custom variants/transformations** — e.g. a wall of
  water that can be frozen into an ice wall. The element specs already list these (water 16
  families / 48 ids, earth 14 families, air 17 families / 43 ids, fire 13 families / 30 ids).
- Each element fights in a **distinct martial-arts style like the show**: fire = Northern Shaolin
  (sharp, linear, explosive), water = Tai Chi (flowing, circular, push-pull), earth = Hung Gar
  (rooted horse stance, heavy stomps and strikes), air = Baguazhang (circle-walking, evasive
  spirals). Animations must make that obvious at a glance.
- **Items with real function and very good textures/models; entities; NPC benders; a settlement per
  nation; the Avatar; scrolls.** All original art, styled to look like the show — never ripped
  assets.
- Every ability must be **spectacular and detailed** — VFX, SFX and animation — and verified by
  actually watching it in game (see the recorder, §4), not only by tests. "Works but looks plain"
  is not done.
- NPC benders and the Avatar are **in scope now**, although the original spec deferred them.

## 2. Branches

| Branch | State | vs master |
|---|---|---|
| `dev` | **Integration of all branches below (2026-11-30); unit 1480 + GameTests 567 green. All new work branches off `dev`.** See `docs/superpowers/sdd/integration/progress.md` | ahead |
| `master` | Phase 1 (engine + Fire) complete; chi bar, cooldown hints, creative free-bending | — |
| `phase-2-water` | Plan 2A done; 2D Tasks 1–7 done; 2B, 2C, 2D 8–18 not started | 26 ahead, 151 behind |
| `phase-3-earth` | Plan 3A done; 3B Tasks 1–2 done; 3B 3–20, 3C, 3D not started | 21 ahead, 151 behind |
| `phase-4-air` | Plan 4A Tasks 1–7 done; 4A 8–12, 4C, 4B not started | 15 ahead, 151 behind |
| `2d-task-5`, `2d-task-6` | already merged into `phase-2-water`; can be deleted | — |
| `phase-1*`, `hotfix-radial-wheel` | merged into master | — |

Dry-run merges into master (`git merge-tree`):
- `phase-3-earth` — merges **clean**.
- `phase-4-air` — conflicts only in `lang/en_us.json`.
- `phase-2-water` — conflicts in `ability/Abilities.java`, `ability/CastRules.java`,
  `core/BenderCapability.java`, `server/AbilityCaster.java`, `lang/en_us.json`,
  `test/.../CastRulesTest.java` (master added chi bar / cooldowns / creative free-bending; water
  added `CastGates`).

## 3. Per-element audit

### Fire (master) — complete but visually weak
- 13 families / 30 ids (`ability/fire/FireAbilities.java`), 50 playerAnimator clips
  (`assets/avatarbending/player_animation/`), 44 ElevenLabs sounds (`sounds/fire/`).
- **Where the bar is low:** VFX are additive particle sprites from one 8-frame 32 px sheet plus
  *untextured* gradient ribbons (`client/vfx/RibbonRenderer.java`, POSITION_COLOR). All 11 construct
  entities use `NoopRenderer` (`client/ConstructRenderers.java`) — fireballs, discs, shields, bolts
  have no geometry. "Bloom" is a 24-line sine UV wobble (`shaders/program/heat_haze.fsh`), no blur.
  No dynamic light, scorch decals, camera shake or impact geometry.
- Animations: 0.3–1.0 s, 2–5 key times, quad easing only, **head bone never keyed**, Fire
  Breathing clips move only torso/arms.
- Deferred in 1E: Ran/Shaw dragon rite; `awakening`, `dancing_dragon.complete` still layered
  vanilla sounds; `ran_shaw_roar` missing.

### Water (`phase-2-water`) — ~30%
- `WaterAbilities.build()` returns an empty list: **0 of 16 abilities castable**. Shared pieces
  exist: `WaterConstruct`, `WaterVfx`, `water_drop` particle, `WaterRamps`, cast gate.
- **9 Important review findings must be fixed before 2D Task 8** (see
  `docs/superpowers/sdd/phase-2/progress.md`): empty water skin gives free casts; source scan
  ignores range/LOS; water placeable in Nether; ice-shatter breaks dirt/sand; hit-face untested;
  edits assume `Direction.UP`; `unregisteredCueFallsBackToVanilla` will break when 2B registers
  sounds; `WaterConstruct.remove()` over-checks; `WaterMassConstruct.onExpire` skips eclipse.
- Plans 2B (gear/culture/sound, 14 tasks) and 2C (world, 16 tasks) not started; 2C not yet reviewed.

### Earth (`phase-3-earth`) — foundation only
- 3A done (matter tags, ground/chi, jing, edit journal, `/bending earth undo`).
- 3B Task 2 (`EarthWorldEdit`) has **4 open major findings**: neighbour blocks not journalled; no
  rollback if a multi-block write throws; drop suppression same-tick only; weak GameTests.
- **0 of 14 abilities** (Lavabending deferred). `EarthSounds` registers ~80 events with no
  `sounds.json`/files. Empty `EarthBlocks/Items/Entities` registries — Plans C/D must add to them
  in place (a second register line crashes startup, ruling P-32).

### Air (`phase-4-air`) — ~7 of 53 tasks
- 4A Tasks 1–7 done (state, capability, attachment/spiritual awareness, chi season, items,
  clothing, tags). Task 7 unreviewed.
- **Failing GameTest:** `AirChiGameTests.sealedRoomReducesAirChiButNeverNegatesIt`
  (`canSeeSky` false in the GameTest lane, `core/air/AirChiSampler.java:22`).
- Air chi is inert: `core/BenderCapability.java:77` ignores element multipliers (wiring is 4B Task 7).
- **0 of 17 abilities, no glider staff**, no air animations/VFX/sounds. 4B plan (29 tasks, 43 ids,
  66 clips) written against the old 1D engine — expect drift after merging master.

### Phase 5 — not planned
Remaining sub-elements (incl. lavabending), nation NPC behaviour, balance, sound pass. Plus, by the
owner's direction: **NPC benders, the Avatar / Avatar State, energybending**.

## 4. Agreed plan

1. **Integrate.** Create `dev` from `master`; merge `phase-3-earth`, `phase-4-air`,
   `phase-2-water`; resolve conflicts (keep master's chi bar/cooldown/creative behaviour *and*
   water's `CastGates`); fix the failing air GameTest; run `./gradlew test` and
   `./gradlew runGameTestServer` green. All further work branches off `dev`; `master` only moves
   when the owner approves.
2. **Foundations (parallel):**
   - **Ability recorder** — nothing exists today. Build `/bending showcase <ability|all>` that sets
     a fixed stage (flat arena, fixed time/weather, target dummies, locked cinematic camera,
     third-person), casts each ability variant, captures frames with the vanilla screenshot path
     (or an async PBO grab) to `run/showcase/<ability>/`, and a script that turns them into an MP4
     plus a contact-sheet PNG with ffmpeg. Add a launch mode (`--quickPlaySingleplayer` + a system
     property) that runs the whole roster unattended and quits; set `pauseOnLostFocus:false`.
     Agents judge quality by reading the contact sheets. Every later ability task must attach its
     contact sheet as evidence.
   - **VFX engine upgrade** — real geometry for constructs (replace `NoopRenderer`): fire orbs, discs,
     shields, lightning bolts, water bodies with refraction-ish shading, ice meshes, rock chunks
     (block models), air vortex shells; textured/scrolling-noise ribbons; true bloom (downsample +
     blur chain); camera shake; scorch/frost decals; more particle sheets (smoke, embers, spray,
     mist, dust, debris, wind streaks). Then re-skin fire with it.
     **Status (branch `vfx-engine`):** built and fire re-skinned; ledger, rulings, per-family
     judgements and llvmpipe timings in `docs/superpowers/sdd/vfx/progress.md`. Other elements use
     it through `VfxSpec.Mesh` / `Shake` / `Decal`, the `VfxSprite` particles and their own ramps.
3. **Element lanes (parallel, one agent per element):** water (fix batch → 2D 8–18 → 2B → 2C),
   earth (Task 2 fixes → 3B → 3C → 3D), air (fixes → 4A 8–12 → 4C → 4B), fire polish pass.
4. **Animation pass** per element with the martial-arts style guide above (head, legs, longer
   anticipation/follow-through, 1–2.5 s signature moves, varied easing).
5. **Sound pass** — ElevenLabs sound-generation for every ability beat (follow
   `build_scripts/generate_fire_sounds.py`: generate each cue once, reuse cached raw files, mono
   44.1 kHz OGG, manifest as test oracle); Fish Audio TTS for kiai/battle shouts and NPC barks.
6. **NPC benders, a settlement per nation, the Avatar, scrolls**, then a review of every ability
   through the recorder until it looks like the show.

## 5. Practical constraints

- **API keys are never committed or printed.** Locally they live in files outside the repo. In any
  other environment read them from env vars `ELEVENLABS_API_KEY` and `FISH_API_KEY`; scripts must
  fail clearly if missing. The ElevenLabs key is restricted to sound generation (`/v1/user`
  returns 401 — that is expected). ElevenLabs credits are limited: generate each cue exactly once.
- The Flow MCP (Google Flow, free Nano Banana images for textures/concept art) only exists on the
  owner's PC; texture work elsewhere must be procedural (Python/Pillow) or done back on that PC.
- Owner's PC: 16 GB RAM — at most ~2 Gradle builds or 1 game client + 1 build at once. Gradle
  daemon is disabled (`gradle.properties`). Toolchain: Java 17 (Forge 47.4.23, MC 1.20.1),
  Python 3.10, ffmpeg.
- Tests: `./gradlew test` (JUnit), `./gradlew runGameTestServer` (GameTests, `avatarbending`
  namespace). Existing previews: `build_scripts/anim_preview/` (Fire Fists wireframe only),
  `build_scripts/render_flythrough.py` (structures only).

## 6. How to watch an ability (the recorder, branch `recorder`)

Every ability change is judged by watching it. Headless, in this container or any Linux box with
Xvfb, ffmpeg and Pillow:

```bash
build_scripts/showcase/run_showcase.sh avatarbending:fire_fists      # one family, every variant
build_scripts/showcase/run_showcase.sh fire_stream,lightning         # a list
build_scripts/showcase/run_showcase.sh fire                          # an element (37 takes, ~9 min)
# shared container: prefix SHOWCASE_GRADLE_LOCK=<the gradle lock file>
```

It opens (or creates) the superflat world `showcase` in `run-showcase/`, stages a fixed arena per
take (dummies, landmarks, noon), performs each variant through the real key path (tap, and a full
charge where the ability charges), records 1280x720 frames in lockstep (60 fps = true game speed),
quits, and builds media under `run/showcase/<family>/<variant>_<tap|full>/`:
`contact.png` (what happened where), `contact_caster.png` (the caster's pose, close up), an MP4, and
`run/showcase/<family>/index.png` (all variants side by side). Read the two contact sheets with the
image tool and attach them to the task as evidence. In a dev client: `/bending showcase <target>`
in a superflat world. Details, rulings and limits: `docs/superpowers/sdd/recorder/progress.md`.
