# Common brief for lane-show-fire implementer sub-agents

Repo /home/user/avatar-bending-arts, branch `lane-show-fire` (already checked out). Minecraft Forge 1.20.1 mod.

Read first (grep / line ranges, not whole large files):
- `docs/superpowers/sdd/LANE_RULES.md` (binding; you are a coding sub-agent of the lane).
- `docs/superpowers/sdd/show-compare/gaps_fire.md`: the show description of your items, with target colours, sizes, timings.

Rules:
- Change the code (VFX, timing, animation, gameplay), not only the numbers in a test. Update tests that pin the old
  values so they pin the new values; never skip, disable or weaken a test.
- Keep `RigAttachmentTest` green (heads and limbs attached). Animation JSON lives in
  `src/main/resources/assets/avatarbending/player_animation/`.
- At most ONE Gradle process at a time (the recorder counts as one). Run long commands with the Bash tool's
  run_in_background option, never with an inner `&`. Compile check: `./gradlew compileJava -q`.
  Unit tests for what you touched: `./gradlew test --max-workers=2 -q --tests '<pattern>'`.
- Record: `build_scripts/showcase/run_showcase.sh <id>` where id is an ability id (`lightning`, records all its
  takes) or a variant id (`lightning_redirect`, only that variant). `lightning:primary_full` does NOT work.
  Output in `run/showcase/<ability>/<take>/` (contact.png, take mp4), e.g. `run/showcase/lightning/primary_full/`.
  For frames at 10 fps around release/impact use ffmpeg on the take mp4 (60 fps real time), e.g.
  `ffmpeg -loglevel error -ss <s> -t 1.2 -i take.mp4 -vf "fps=10,scale=640:-1,tile=4x3" out.png`.
- READ the contact sheet and the 10 fps tiles with the Read tool and judge strictly: "would a viewer of the show
  recognise this move in this frame?" Measure: size in blocks (the caster is about 1.8 blocks tall), how long
  the effect is visible, colour (sample pixels with python PIL: median of saturated flame pixels).
  At most 3 record-judge-fix rounds per move.
- Evidence: copy the final contact sheet as JPEG (quality 80, width <= 1600) over the old one at
  `docs/superpowers/evidence/fire/<ability>_<variant>.jpg` (python PIL).
- Commit in small commits with messages ending with exactly these two lines:
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`
  `Claude-Session: https://claude.ai/code/session_01RfGAotme6sxRjNaE47Ds96`
  Push with `git push -q origin lane-show-fire` after each fix. No model names in code, comments or docs.
- Do not message the coordinator. Do not edit `gaps_fire.md` or `progress_fire.md` (the lane does that).

Report back (short, under 300 words): per item the commit, what changed, the measured result in the final images
(size, duration, colour hex), the paths of the final contact sheet and 10 fps tile images you read, and anything
still wrong. Be honest: say what you did not verify.
