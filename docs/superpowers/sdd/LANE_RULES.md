# Rules for parallel lanes (read before any work)

Several cloud sessions and agents work on this mod at the same time. The coordinator session
(session_01RfGAouYW6XPdgB7P1aKzJR) is the integrator: it merges lane branches into `dev`.

## Branches
- Each lane works on its own branch created from `origin/dev` (e.g. `lane-water`). Never push to
  `master` or `dev`. Push your branch after every milestone.
- Merge `origin/dev` into your branch at the start of each work block and before you report
  "ready to merge". Resolve conflicts on your branch, never on `dev`.
- Report milestones and blockers to the coordinator with the `send_message` tool
  (session_id `session_01RfGAouYW6XPdgB7P1aKzJR`): `READY TO MERGE <branch> <commit>: <what>`,
  or `BLOCKED: <what>`. Keep messages short and factual.

## Shared files (merge-friendly edits only)
- `assets/avatarbending/lang/en_us.json`: add keys in your element's own contiguous block; never
  reorder or reformat other keys. (The integrator merges this file key by key.)
- `AvatarBending.java`: add registration lines only inside your element's block.
- `network/Net.java`: append `registerMessage(id++, ...)` lines at the END only.
- `ability/Abilities.java`: one bootstrap line per element.
- `client/ConstructRenderers.java` and the VFX toolkit belong to the `vfx-engine` lane until it is
  merged: register your renderers in a separate class for your element
  (e.g. `client/water/WaterConstructRenderers.java`).
- A registry class may only be registered ONCE (ruling P-32): extend the existing element registry
  classes (`EarthItems`, `AirItems`, ...) in place.
- Scroll items (ruling N-5): `lane-npc-avatar` registers the scroll items of EVERY element (one
  scheme, used by the Avatar path). Element lanes never register `scroll_<family>` items; their loot
  tables and teaching moments reference those ids.
- The Avatar (merged from `lane-npc-avatar`): casts check `bends()` / `tierFor()` instead of a single
  element; the Avatar State costs no chi and divides cooldowns by 4. Build on that, do not bypass it.
- If your element gets its own chi sampler, update `FirePassivesGameTests.otherElementsKeep...`
  (its control element must be one that still uses the flat default).

## Quality bar (HANDOFF section 1)
- Every ability: gameplay + JUnit + GameTests + VFX + animation + sound, and it must LOOK like the
  show. Variants and transformations are real (e.g. a water wall can be frozen into an ice wall).
- Martial-arts style per element, obvious at a glance: fire Northern Shaolin (sharp, linear,
  explosive), water Tai Chi (flowing, circular, push-pull), earth Hung Gar (rooted horse stance,
  heavy stomps and strikes), air Baguazhang (circle walking, evasive spirals). Key the head and legs,
  long anticipation and follow-through, 1-2.5 s signature moves, varied easing. Pose reference:
  `docs/superpowers/specs/2026-10-02-animation-pose-reference.md`.

## Evidence: watch every ability
- The recorder lives on branch `recorder` (`build_scripts/showcase/run_showcase.sh <ability id>`,
  see `docs/superpowers/sdd/recorder/progress.md`). Merge `origin/recorder` (or `origin/dev` once
  it is merged) as soon as it exists.
- For every ability task: record it, READ the contact sheet with your image tool, judge it honestly
  against the element spec and the show, iterate until it is right. Commit the contact sheet as a
  JPEG (quality ~80, width <= 1600 px) at `docs/superpowers/evidence/<element>/<ability>.jpg` and
  put your one-paragraph judgement in the lane's progress.md. Never claim a visual result you have
  not seen in an actual image.
- New construct geometry, ribbons, bloom, decals, shake and particle sheets come from the
  `vfx-engine` branch. Merge `origin/vfx-engine` when its progress.md says the toolkit is usable;
  until then keep each ability's visuals in one place so they can be re-skinned.

## Sound
- Ownership: each element's ABILITY lane owns that element's sound catalog (registry class,
  sounds.json, generator script, manifest) and every ability cue. Gear, world and NPC lanes add only
  their own item/block/world/voice cues INTO that catalog, after merging the ability lane's branch and
  checking its manifest. Never create a second catalog; never request an id that the manifest has.
- ElevenLabs sound generation only, following `build_scripts/generate_fire_sounds.py`: each cue is
  generated exactly once, raw files cached and reused, mono 44.1 kHz OGG, a manifest that is also
  the test oracle. Credits are limited: never regenerate a cue that succeeded; run one cue first to
  prove the pipeline before a batch.
- The key comes only from env `ELEVENLABS_API_KEY`. In these cloud sessions the network proxy injects
  the key header for api.elevenlabs.io: run with `ELEVENLABS_KEY_VIA_PROXY=1`. `/v1/user` answering
  401 is expected. Fish Audio TTS (shouts, NPC barks): env `FISH_API_KEY`, same proxy rule for
  api.fish.audio. Never print, log or commit a key.

## Process
- Model split (owner rule, 2026-11-30 21:00 UTC): the lane session itself (Opus) only PLANS,
  writes briefs, REVIEWS diffs and contact sheets, and integrates. All CODING (implementation, test
  writing, asset scripts, fixes) is done by sub-agents started with the Agent tool and `model: "sonnet"`.
  Reviews of a sub-agent's work may use an Opus sub-agent or the session itself. Do not code directly
  in the lane session except for trivial one-line merge fixes.
- SDD as before: per-task briefs, reviews, and `docs/superpowers/sdd/<lane>/progress.md` with a
  resume point, rulings ("Ruling: X - cost if wrong: Y") and open findings, committed often.
- Use sub-agents inside your session for independent tasks (implementer, reviewer), but at most two
  Gradle builds at once per container (a 4-core, ~15 GB machine; a client run counts as one).
- `./gradlew test` and `./gradlew gameTestAll` (runGameTestServer + runGameTestServerWorldgen) must be green before "ready to merge"
  (known flake: `FireBreathingGameTests.theWallLightsALineOfFire...`, report it, do not hide it).
  Never skip, disable or weaken a test to get green.
- GameTest plots move whenever any lane adds tests (they sit under natural terrain near y=-60).
  A test must not depend on where its plot lands: never leave a test cell open to the terrain
  above it (falling gravel/sand, water), clear and build the volume a test flies or moves in, set
  the biome/weather it needs, and change config only through in-memory overrides (never `.set()`
  on a ForgeConfigSpec value: the file watcher reloads it and races other tests).
- Recordings made before dev aaea13af (recorder camera rotation fix) show particle billboards
  turned toward the player's view, not the camera: re-record particle looks before judging them.
- Headless client: `Xvfb :99 -screen 0 1280x720x24 &` then
  `DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe ./gradlew runClient`.
- Commit messages end with the two trailer lines the coordinator uses
  (`Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` and the `Claude-Session:` line of
  YOUR session). No model names in code, comments or docs. All art and audio original.

## Token-efficient mode (owner rule, 2026-12-01)
The owner asked for slower progress that uses fewer tokens. Until the coordinator says otherwise:
- Only 5 lanes run: lane-water, lane-earth, lane-air, lane-fire, lane-npc-avatar. All other lanes stay
  paused; their open work is handed to the lane of the same element (see the lane's resume message).
- Coding only by sub-agents with `model: "sonnet"`. One review per ability family (Opus: the lane itself
  or one reviewer sub-agent), not one per task. At most ONE Gradle build at a time per session.
- Watch every ability, but at most 3 record-judge-fix rounds per ability; if it is still wrong, write the
  finding in progress.md and go on.
- Judge strictly (coordinator spot checks 2026-12-01 found PASS verdicts on an invisible tornado and a
  frame-filling smoke cloud): for each take ask "would a viewer recognise this ability from the show in this
  frame?" The main effect must be clearly visible at recorder distance; a 2-tick tap windup on a signature
  move is a FAIL; effects must not hide the caster or target for more than a moment.
- Reviewers must also check that the head and limbs stay attached to the body in every frame (sample at
  10 fps around the release); a head or limb that floats off the torso is a FAIL.
- Read files with grep / line ranges, not whole large files. Do not paste logs into messages.
- Messages to the coordinator: only `READY TO MERGE <branch> <commit>: <what>` or `BLOCKED: <what>`,
  one or two lines. No status messages.
- On a `STOP` message: finish or commit the current task as WIP, push, write the resume point, stop.
- Context size (2026-12-01): every turn re-reads the whole session context, so a session at 600k tokens
  costs ~5x more per turn than a fresh one. When you report READY for a family, also make sure your
  progress.md resume point is complete (next task, open findings, WIP branches) and STOP after the
  READY message. The coordinator starts a fresh session for the next family from that resume point.
  Exception (13:16): a session whose groups are small may send up to TWO READY reports when its brief
  says so; then it stops.
