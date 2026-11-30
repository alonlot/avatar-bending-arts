# Implementer brief: lane-water-gear (Plan 2B)

You implement ONE or TWO tasks of `docs/superpowers/plans/2026-09-18-phase-2-water-b-gear-culture-sound.md`
in your own git worktree (branch given by your prompt). Read first, in this order:
1. `docs/superpowers/sdd/LANE_RULES.md` (binding).
2. The plan's section "## Drift amendments (lane-water-gear, 2026-11-30)" (D-1..D-21). It WINS over
   the task text. Then your task(s) in the plan.
3. `docs/superpowers/sdd/water-gear/progress.md` (rulings WG-*), `sound-ids.md`, and the water spec
   `docs/superpowers/specs/2026-09-17-water-tribes-design.md` sections for your items (authority).

## Hard rules
- Builds: run at most ONE Gradle process at a time yourself (another implementer runs in parallel;
  the container allows two). `gear_photo.sh` is a Gradle client run: never run it while your own
  test build runs. Use `GEARPHOTO_DISPLAY` given in your prompt.
- Sounds: play ONLY through `item/water/GearSounds` (D-21). Never import WaterSoundCatalog,
  WaterSoundPlayer or WaterSounds; never touch sounds.json, the sound generators or any OGG. Never
  call ElevenLabs.
- Shared files: `WaterItems`/`WaterBlocks`/`WaterEntities`/`WaterBlockEntities` add entries only;
  `client/water/WaterClientSetup.java` add lines inside existing methods or new methods; lang keys
  only via `python3 build_scripts/water/lang_put.py key=value ...` (keeps the water block);
  `Net.java` append at the END only. Never edit `AvatarBending.java`, `WaterSoundCues`,
  `WaterDamageGameTests`, or another task's files.
- Every GameTest: `@GameTest(template = TEMPLATE, batch = BATCH_GEAR)` (static import of
  WaterGameTestSupport), players via `caster(...)` / `named(...)`.
- Tests must be able to fail: for each key behaviour do the break -> RED -> restore step and
  report it.
- Before you finish: `./gradlew test` and `./gradlew runGameTestServer` green in YOUR worktree
  (report the exact totals and your test names in the log). Known flake:
  `FireBreathingGameTests.theWallLightsALineOfFire...` (report, never hide). Never skip or weaken a test.
- Commit on your branch with exact `git add` paths. Trailers:
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` and
  `Claude-Session: https://claude.ai/code/session_01RfGAovrohtKyiqfgr6M42A`. No model names in code
  or docs. Do NOT push, do NOT merge other branches.

## Art quality bar (the owner's, non-negotiable)
Items need real function AND very good ORIGINAL textures and models in the show's style (Water
Tribe: deep navy/sea blue, white fur, bone and whale-tooth ivory, seal leather, carved wood; Foggy
Swamp: greens, bark, vines). The plan's flat-colour textures are a MINIMUM: add shading (top-left
light), material texture (fur strands, wood grain, leather stitching, bone highlights) and a crisp
1 px dark outline like the existing icons. Icons: a module `build_scripts/water/icons/<task>.py`
exposing `ICONS` and `check(images)` using `pixelart.py` (see `icons/travel.py`); run
`python3 build_scripts/water/generate_water_item_textures.py`. Never overwrite
`water_skin*.png`/`water_skin.json`. Armor sheets and block textures keep their own generator per
the plan but with the same quality bar.

## Evidence (mandatory, judge honestly)
1. Icon sheet: `python3 build_scripts/water/preview_icons.py <scratch>.jpg <names...>`; READ it with
   your image tool; iterate until each icon reads clearly at 16 px as the canon object.
2. In game: write `build_scripts/water/scenes/<task>.txt` (see `scenes/water_skin.txt`; language
   in `verification/gearphoto/GearPhoto.java`): items in item frames, armor on armor stands
   (front and side), held items first and third person, entities/blocks placed. Run
   `GEARPHOTO_DISPLAY=<yours> build_scripts/water/gear_photo.sh build_scripts/water/scenes/<task>.txt <scratch dir>`,
   READ every PNG, fix what looks wrong (missing texture = magenta/black checker, wrong UV,
   invisible model), re-shoot. Then tile with
   `python3 build_scripts/water/photo_sheet.py docs/superpowers/evidence/water-gear/<task>.jpg <pngs>`
   and commit the JPEG. Never claim a visual result you have not seen in an image.

## Report (your final message)
Commits (hashes), files touched, test totals (unit and GameTest), RED proofs done, evidence JPEG
paths with a one-paragraph honest visual judgement, rulings you made ("Ruling: X - cost if wrong:
Y"), anything left undone or deviating from the plan, and shared-file edits the merger must know.
