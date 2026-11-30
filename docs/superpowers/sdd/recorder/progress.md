# SDD ledger: ability recorder (HANDOFF section 4, item 2)

Branch `recorder`, from `dev` 71fb403 (2026-11-30, cloud session, Linux container).

The recorder is how an agent WATCHES an ability: it stages the ability on a fixed arena, performs it
through the real client input path, records frames, and builds an MP4 plus contact sheets that an
agent reads with its image tool. Every later ability task attaches its contact sheets as evidence.

## How to run it

Unattended (headless, the normal way):

```bash
# one ability (all its variants, tap + full charge where it charges)
build_scripts/showcase/run_showcase.sh avatarbending:fire_fists
# a comma list, an element, a single variant, or everything
build_scripts/showcase/run_showcase.sh fire_fists,fire_stream,lightning
build_scripts/showcase/run_showcase.sh fire
build_scripts/showcase/run_showcase.sh avatarbending:jet_propulsion_wall_run
build_scripts/showcase/run_showcase.sh all
```

On the shared cloud container, gradle must hold the shared lock; the script does that when told:

```bash
SHOWCASE_GRADLE_LOCK=/tmp/claude-0/-home-user-avatar-bending-arts/bb9f5d6a-e0ab-40cc-a474-8f178f847633/scratchpad/gradle.lock \
  build_scripts/showcase/run_showcase.sh avatarbending:fire_fists
```

Environment knobs (all optional): `SHOWCASE_DISPLAY` (default `:97`), `SHOWCASE_TIMEOUT` (s, default
7200), `SHOWCASE_WIDTH`/`SHOWCASE_HEIGHT` (default 1280x720), `SHOWCASE_LOCKSTEP` (default true),
`SHOWCASE_FPT` (frames per game tick under lockstep, default 3), `SHOWCASE_CAMERA`
(`rx,uy,fz,lookRx,lookUy,lookFz,vfov` in the caster's frame: right, up, forward),
`SHOWCASE_SKIP_MEDIA=1`.

What the script does: starts Xvfb on the display (or reuses one already served), merges
`run-showcase/options.txt` (pauseOnLostFocus false, sound 0, render distance 6, gui scale 2, no view
bobbing, no vsync, no onboarding), runs `./gradlew runShowcase -Pshowcase=<target>` with
`LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe`, waits (killing the whole process group on
timeout), checks `run/showcase/_status.json`, runs `make_media.py` on this run's takes. Exit 0 only
when every take recorded and every media file was built (3 Xvfb, 4 no status, 5 a take failed,
6 media failed). Game log: `run/showcase/_logs/run-<stamp>.log`.

Gradle directly: `./gradlew runShowcase -Pshowcase=<target>` (plus `-PshowcaseLockstep`,
`-PshowcaseFpt`, `-PshowcaseCamera`, `-PshowcaseWidth`, `-PshowcaseHeight`); needs a DISPLAY.

In a normal dev client (`runClient`, a superflat world, op): `/bending showcase <target>`. The same
director runs; frames go to `run/showcase/`.

Media again without re-recording: `python3 build_scripts/showcase/make_media.py run/showcase`
(`--take fire_fists/primary_full`, `--status run/showcase/_status.json`, `--no-video`).

## Output

```
run/showcase/<family>/<variant>_<tap|full>/frame_NNNNN.png   1280x720 frames
run/showcase/<family>/<variant>_<tap|full>/meta.json         see below
run/showcase/<family>/<variant>_<tap|full>/<family>_<variant>_<hold>.mp4   H.264, true game speed
run/showcase/<family>/<variant>_<tap|full>/contact.png       4x5 wide frames, labelled, events marked
run/showcase/<family>/<variant>_<tap|full>/contact_caster.png  same frames, steady caster close-up
run/showcase/<family>/index.png                               one row per take: windup, release, +4/+12/+30 ticks
run/showcase/_status.json                                     the last run: ok, every take, its action-bar text
```

`meta.json`: ability, family, variant, hold kind and ticks, stage profile, lockstep and frames per
tick, playback fps, game ticks, frame count, size, wall time, measured render fps, grab ms per
frame, lockstep timeouts, camera, events (`windup_tick`, `release_tick`, `impact_tick` = the frame
tick at which each is first visible; impact = the first tick a dummy shows hurt, fire or death),
`action_bar` (refusal or other action-bar messages seen during the take, e.g. a gate denial), and
per frame `i`, `tick`, `partial`, `wall_ms`, `caster_box` (the caster's projected box in pixels).

Reading a take: open `contact.png` (what happened where) and `contact_caster.png` (the pose: arms,
legs, head). The coloured frames are WINDUP (key down), RELEASE (key up) and IMPACT. `index.png`
compares a family's variants side by side. The MP4 is for people.

## What exists

| Piece | File |
|---|---|
| Roster (pure, unit-tested): which takes a target means | `showcase/ShowcaseRoster.java`, test `ShowcaseRosterTest` |
| `/bending showcase <target>` (op 2) | `showcase/ShowcaseCommand.java` |
| Arena staging (server) | `showcase/ShowcaseStage.java` |
| Own network channel (Start, Stage, Staged, Finish) | `showcase/ShowcaseNet.java` |
| Server tick gate for lockstep | `showcase/Lockstep.java` |
| Director: input, capture, meta, status | `showcase/client/ShowcaseDirector.java` |
| Scripted client timer | `showcase/client/LockstepTimer.java` |
| Locked cinematic camera + caster box projection | `showcase/client/ShowcaseCamera.java` |
| Frame grab + off-thread PNG writer | `showcase/client/FrameRecorder.java` |
| Unattended boot (world create/open, command, quit) | `showcase/client/ShowcaseBoot.java` |
| Gradle run `runShowcase` | `build.gradle` (`runs.showcase`, parent `client`, dir `run-showcase/`) |
| Launcher | `build_scripts/showcase/run_showcase.sh` |
| Media | `build_scripts/showcase/make_media.py` |

(all Java under `src/main/java/com/avatarbending/`)

### A take, step by step
1. Director sends `Stage(index, target)`. The server rebuilds the arena and stages the caster, replies
   with the caster's position.
2. 20 ticks to settle (teleport, entity spawns and chunk rebuilds reach the client).
3. Capture starts (and lockstep). 10 ticks of pre-roll.
4. The variant key goes down (`KeyBinds.MODIFIER` for MODIFIER, vanilla sneak for SHIFT), and
   `KeyBinds.BEND.setDown(true)`. `KeyBinds.onClientTick` itself then does exactly what it does for
   a player: windup prediction, `CBeginChargePacket`, the hold, and on key-up
   `Abilities.REGISTRY.resolve(equipped, VariantInput.current())` and `CUseAbilityPacket`. Hold: 2
   ticks (tap) or 36 ticks (full, `MAX_CHARGE_TICKS + 6`). The variant key stays down 3 ticks past the
   release.
5. Follow-through: at least 40 ticks; ends after 10 quiet ticks (caster on the ground and no
   non-mob, non-item entity in the arena, i.e. constructs and projectiles gone), at most 160.
6. Frames flushed, meta written, next take.

### Stage
Superflat overworld only (the command refuses elsewhere: it clears a 52x52x34 box). Floor = the flat
world's natural surface, probed once outside the arena. 40x40 smooth stone with a polished-andesite
rim, cleared to 34 blocks up every take (reverts all world edits, fire included) and all non-player
entities removed. Landmarks: a distance scale in the floor along the line of fire (yellow every
block, red every 5, black under the caster), a 3-block quartz pillar, a 6-block blackstone pillar and
a low stone-brick wall behind the dummies. Noon, clear, gamerules doDaylightCycle, doWeatherCycle,
doMobSpawning and doMobLoot false. Dummies: an armoured zombie 7 blocks ahead, husks at (left 3, 9)
and (right 1, 10). Caster: awakened to the ability's element, Master tier, ONLY the family learned
and equipped, cooldowns cleared, chi full, inventory empty, creative (free casting), at the floor's
black block facing the dummies (pitch 3 degrees). Stage profile `wall_ahead` (Jet Propulsion's wall
run) adds a 5-wide, 5-high wall one block in front of the caster.

### Camera
The local player stays the camera entity, in third person (`THIRD_PERSON_BACK`), HUD hidden. Every
frame `ViewportEvent.ComputeCameraAngles` replaces the camera position (protected
`Camera.setPosition(Vec3)`, found by signature) and angles, and `ComputeFov` fixes the vertical FOV.
Default: 6.5 blocks to the caster's right, 1.5 forward, 2.5 up, aimed at a point 4 ahead, 0.7 left,
1.1 up; vertical FOV 56. The caster stands about 18 % in from the left edge and is about 30 % of the
frame height; all three dummies, the line of fire and the landmarks are in frame. Locked: it does not
move unless the caster moves more than 1.5 blocks from the staged spot; then camera and aim follow the
displacement (smoothstep ramp to full follow at 4 blocks), computed from the interpolated position at
each frame's partial tick, so jets, dashes and wall runs stay framed without jitter.

`contact_caster.png` is the readability fix for the caster's size: the client projects the caster's
box into every frame (`caster_box` in meta), and make_media cuts a fixed-scale crop (1.4 x the
median box height, frame aspect) centred on it.

## Capture strategy and measured fps

Measured on this container (4 cores, llvmpipe, shared with another agent):

| Mode | Size | Render fps (wall) | Frames per game second | Notes |
|---|---|---|---|---|
| Wall clock, no lockstep | 960x540 | 25.3 (fire_fists tap), 39.5 (full) | 25 - 40, uneven (1 - 2 frames per tick) | run 2026-11-30 18:27 |
| Lockstep, 3 frames/tick | 1280x720 | 24 - 30 (fire_fists, fire_stream, lightning) | exactly 60 | game runs at 0.4 - 0.5x real time |

The wall-clock rate is near the 20 fps threshold, varies with the effect on screen and gives some
ticks one frame and others two, so **lockstep is the default**: the client timer is scripted (one
client tick every 3 rendered frames at partial ticks 0, 1/3, 2/3) and the integrated server is gated
to one tick per client tick (`Lockstep`: the client releases a permit after each of its ticks, the
server takes it at tick start and returns one at tick end, the client waits for that before its
next tick; all waits bounded, timeouts counted in meta - 0 in every run so far). Playback at
60 fps is true game speed and no tick is skipped. Grab cost: 3.4 ms per frame at 960x540, 6.8 ms at
1280x720 (glReadPixels via `Screenshot.takeScreenshot`); PNG encoding is on two writer threads with a
48-frame queue (the render thread waits if it fills). A full fire run (`fire`: 37 takes) took 516 s end to end (game launch, world load, 37 takes, clean quit), plus
about 2 minutes of make_media.

## Rulings

- **R-REC-1 Dev-only, out of the shipped jar.** Everything lives in `com.avatarbending.showcase`,
  excluded by `gameTestOnlyPatterns` in build.gradle (jar and jarJar). The command attaches to the
  `/bending` literal from its own `RegisterCommandsEvent` subscriber (Brigadier merges literals), and
  the recorder has its own channel (`avatarbending:showcase`, accepts a peer without it), so no
  shipped class references it and `Net`'s packet ids are untouched. Verified 2026-11-30: `unzip -l build/libs/avatarbending-0.1.0.jar | grep -c showcase` = 0
  (and `com/avatarbending/client/KeyBinds*` present).
- **R-REC-2 Dummies keep their AI.** A NoAI mob ignores knockback and gravity, which hides exactly
  what the dummies are for. They get movement speed 0, follow range 0, no reinforcements, no loot,
  so they stand still but fly back, burn and die visibly.
- **R-REC-3 The player stays the camera entity.** With a separate camera entity
  (`setCameraEntity`) the local player stops applying its movement input AND stops sending its
  position to the server (`LocalPlayer.serverAiStep` and `sendPosition` both check
  `isControlledCamera()`), which would break movement abilities and sneak variants. The camera position is overridden in
  `ComputeCameraAngles` instead, in third person, so the player model, its playerAnimator layers and
  its physics are exactly as in play.
- **R-REC-4 Input = the real key mappings.** The director only calls `KeyMapping.setDown` on
  `KeyBinds.BEND`, `KeyBinds.MODIFIER` and `options.keyShift`; `KeyBinds` sends every packet. No
  server shortcut, no direct packet. Sneak is the real vanilla sneak, so a SHIFT take shows the
  crouch.
- **R-REC-5 Lockstep by default** (measurements above). `SHOWCASE_LOCKSTEP=false` records against
  the wall clock (playback fps = measured frames per game second) for comparison.
- **R-REC-6 Own game directory.** `runShowcase` runs in `run-showcase/` (its own options.txt and
  `saves/showcase`) and writes media to `run/showcase/` (`-Davatarbending.showcase.out`), so it never
  rewrites the dev client's options or worlds.

## Known limits

- Fixed single angle (plus the derived close-up). A second, side angle per take is not built.
- Lockstep only exists with the integrated server (singleplayer). On a remote server the director
  records against the wall clock.
- The follow camera keeps a caster that moves far in frame, but anything the caster launches beyond
  the dummies (13+ blocks) leaves the frame.
- The end of a take is a heuristic (40 to 160 ticks, 10 quiet ticks); burning ground fire does not
  count as activity, so a take may end while fire still burns.
- Abilities that need a situation the stage does not build (an incoming bolt for Lightning
  Redirect, water sources for water) perform with nothing to act on; the action bar text in meta
  and the sheet header shows a refusal when there is one.
- Client effects that use the wall clock would run slow under lockstep; none found (grep for
  getMillis / nanoTime in mod client code: none).
- No sound (no OpenAL device in the container).

## Findings for the element lanes (seen in recorder output, not fixed here)

Recorded 2026-11-30, `fire` roster, 37 takes, all recorded (status ok). The server's own log
(`run-showcase/logs/debug.log`, "Release: ...") shows all 37 releases `fired=true` with the variant
id the key implies (MODIFIER -> `fire_stream_track`, `lightning_redirect`, ...; SHIFT ->
`flame_knives_heat_touch`, `jet_propulsion_wall_run`, `fire_breathing_smoke`, ...) and
`serverCharge=1.0` on every full hold, 0.03 to 0.1 on taps. No action-bar text was seen in any take,
so the action-bar capture is not yet proven by a real refusal.

What the sheets I read show (impressions for the fire polish lane, not verdicts):
- Fire Fists, full hold: during the 36-tick hold the pose changes once (stance widens about 4 ticks
  in) and then holds still; the punch (arm fully extended, lunge) appears about 6 ticks after the
  key is released, with an elongated flash toward the dummy, flames on the dummy and knockback.
  Part of that 6-tick delay may be recorder latency (under lockstep each packet hop costs up to one
  tick): check against a live client before treating it as an animation bug.
- Fire Stream, full hold: clear lunge windup; on release a faint beam, then a stream that sets the
  dummies and the floor alight and knocks the zombie back into the wall.
- Lightning, full hold: arms forward during the hold; the bolt is visible for only a few ticks as a
  thin white squiggle plus a vertical white streak over the target; the zombie dies (fire column,
  death poof). The bolt is easy to miss at 60 fps.
- Fire Breathing (primary, wall, smoke): the flames rise as vertical columns about 3 to 4 blocks in
  front of the caster rather than a cone reaching forward; no take hit a dummy (7+ blocks away). The
  wall variant leaves a line of ground fire 3 to 6 blocks out. Smoke shows as dark specks.
- Jet Propulsion, full hold: the caster flies off low and far (the follow camera keeps it framed);
  no exhaust flame is visible on the sampled frames.
- Jet Propulsion wall run: crouch at release, climbs the 5-high wall, vaults over, rises, lands.
- Lightning Redirect: the stage has no incoming bolt, so only the redirect pose is recorded.
- Takes with no dummy impact: flame_knives (all three), fire_blade primary, blazing_ring (both),
  flame_shield (all four), leg_forms (all three), flame_charge_recoil, jet_propulsion (all four),
  fire_breathing (all four), lightning_redirect. Some are expected (shields, movement); the rest need
  a look at their sheets.

## Evidence contact sheets

Read with the image tool on 2026-11-30 (JPEG copies committed under `evidence/`; the full-size
PNGs, MP4s and per-family `index.png` live in the run directory, which is not committed):

| Sheet | Run path |
|---|---|
| `evidence/fire_fists_primary_full_contact.jpg` | `run/showcase/fire_fists/primary_full/contact.png` |
| `evidence/fire_fists_primary_full_caster.jpg` | `run/showcase/fire_fists/primary_full/contact_caster.png` |
| `evidence/fire_stream_primary_full_contact.jpg` | `run/showcase/fire_stream/primary_full/contact.png` |
| `evidence/lightning_primary_full_contact.jpg` | `run/showcase/lightning/primary_full/contact.png` |
| `evidence/jet_propulsion_primary_full_contact.jpg` | `run/showcase/jet_propulsion/primary_full/contact.png` |
| `evidence/jet_propulsion_wall_run_contact.jpg` | `run/showcase/jet_propulsion/shift_tap/contact.png` |

Also read: `run/showcase/fire_fists/primary_tap/contact_caster.png`,
`run/showcase/fire_breathing/index.png`, `run/showcase/lightning/modifier_tap/contact.png`.

What they show about the recorder itself: the caster is in frame in every frame of every sheet read,
about 30 % of the frame height in the wide view and about 70 % in the close-up, where arms, legs and
head are readable (punch extension, lunge, crouch). Windup, release and impact are marked and land
on the right frames. The camera does not move in grounded takes and follows smoothly when the
caster flies or climbs. No frames are missing under lockstep: every tick has exactly 3 frames except
the first (meta check). Timing: tick labels advance 1/3 per frame and 60 fps playback is real time.

## Air gear takes (append-only)

`air_gear` (or `air_glider`, `air_tattoo`, `air_items`, `air_gear:<action>`): the airbender with tattoos and the shaved head; glider staff flight from a raised platform (sneak+use snaps the wings open, use launches, look turns steer), tattoo turntables (body, head), fans and closed staff in hand. Pure roster `showcase/GearTakes`, server `GearStage`, client driving in `ShowcaseDirector.driveGear`. Output `run/showcase/gear_air/primary_<action>/`.
