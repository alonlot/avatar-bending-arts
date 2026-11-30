# SDD ledger: VFX engine upgrade

Branch `vfx-engine` from `dev` 71fb403, dev c747596 (recorder) merged in (cloud session, Linux,
llvmpipe). Plan: `plan.md`.

## Resume point

All pieces 1-8 built, committed and pushed; every fire family recorded with the recorder at High
(and five families in blue fire, two with shaders disabled, three at Medium) and judged below.
`./gradlew test` green (1609 tests) and `./gradlew runGameTestServer` green (all 626 GameTests, twice: before and after the last look pass).
NEXT (polish, not blocking): the per-family "still weak" notes in the evidence table; a dynamic
light for big flashes; water/air/earth reuse the toolkit (water bodies = SHELL/TUBE with a water
ramp, ice = block models, vortex = CONE/SHELL with spin, rock chunks = block models + DEBRIS).

How to look again: `SHOWCASE_DISPLAY=:96 SHOWCASE_GRADLE_LOCK=<lock> build_scripts/showcase/run_showcase.sh fire`
then read `run/showcase/<family>/index.png`. Quality for the recorder is
`run-showcase/config/avatarbending-client.toml` (`quality = "high"` was used). Blue fire:
`AVATARBENDING_SHOWCASE_BLUE=1`. No shaders (fallback path): `AVATARBENDING_VFX_NO_SHADERS=1`.
Glow chain timing: `AVATARBENDING_VFX_PROFILE=1` (logs ms/frame every 5 s).

## What exists (all client code under `client/vfx`, pure code under `primitive/vfx`)

| Piece | Where |
|---|---|
| Mesh toolkit (pure, tested): billboards, axial quads, strips, tubes, shells/domes, cones, crescents, curtains, annuli, branching bolts | `primitive/vfx/*`, `MeshBuildersTest`, `VfxMathTest` |
| Shake, bloom, decal, flicker maths (pure, tested) | `primitive/vfx/{CameraShake,BloomMath,DecalMath,Flicker}` |
| Spec parts `Mesh` / `Shake` / `Decal`, `MeshKind`, `DecalKind`, codec | `ability/VfxSpec`, `network/VfxSpecCodec`, `VfxSpecCodecTest` |
| Construct renderers (replace NoopRenderer) | `client/ConstructVfxRenderer`, `client/ConstructRenderers` |
| Frame draw queue (main + glow buffer) | `VfxDrawQueue`, `VfxFrame` |
| Mesh looks per kind | `MeshPainter`, `MeshEffects` |
| Textured scrolling ribbons, electric ribbons | `RibbonRenderer` |
| Bloom + masked heat haze | `GlowPipeline`, `AvatarPostChain` (heat bookkeeping), shaders `shaders/core/bloom_*`, `heat_haze` |
| Emissive cel/glow shader | `shaders/core/vfx_mesh.*`, `vfx_particle.*`, `VfxShaders` |
| Particle sheets + types | `vfx/VfxSprite`, `vfx/VfxParticleOptions`, `registry/ModParticles`, `VfxParticle`; art `build_scripts/vfx/gen_{flame,particles,mesh_textures}.py` |
| Camera shake, decals | `CameraShaker`, `DecalRenderer`; config `cameraShake`, `decals` in `VfxConfig` |
| Fire vocabulary | `ability/fire/FireLook` (windup, release, impact, scorch, smoke) |
| Windup glow at the hand | `ChargeEmberCue.glow` (every charging fire ability) |
| Dev bench (pre-recorder) | `client/dev/VfxDemoDriver` (env `AVATARBENDING_VFX_DEMO`) |

## Rulings

- Ruling V-1: Construct look travels through the VfxSpec seam (new `Mesh` part on the anchored
  sustained effect), not through new synced entity data. The construct renderer draws the meshes
  of the effect anchored to it. Cost if wrong: a viewer who starts tracking a construct mid-flight
  sees no body until the server re-sends its effect (same limitation the ember stream already has).
- Ruling V-2: The glow buffer shares the main target's DEPTH TEXTURE (attached, not copied). Cost
  if wrong: a driver that refuses the attachment gets no bloom (checked: framebuffer status; the
  chain disables itself with one error line). Works on Mesa llvmpipe.
- Ruling V-3: Medium (the default) gets a cheap bloom (2 levels from 1/4 size), no haze; Low gets
  none; High/Ultra 3/4 levels from 1/2 plus haze. Cost if wrong: Medium users pay ~3-5 ms on
  software GL (measure before changing).
- Ruling V-4: Mod geometry is drawn premultiplied (blend ONE, ONE_MINUS_SRC_ALPHA) with a per-batch
  opacity, so flames keep a cel silhouette in daylight and still glow at night. Pure additive made
  everything wash out to white against the sky in the first frames.
- Ruling V-5: Anchored BOLT meshes reach back toward where the anchor first appeared (clamped to
  their length): the flying lightning strike draws its own channel without per-tick updates.
- Ruling V-6: Sustained effects ignore Shake and Decal parts (one-shot only). Cost if wrong: a
  rumbling held effect has to send one-shot shakes itself.

## Findings

- F-1 Vanilla `ShaderInstance.apply()` re-applies the json blend only when it differs from the last
  applied BlendMode; our draws set the blend explicitly AFTER `apply()`.
- F-2 Vanilla particle shader discards alpha < 0.1, which kills premultiplied soft edges; the mod
  particle shader has its own body without that discard.
- F-3 First in-game frames (dev bench, High): everything read as white blobs (additive layers plus
  bloom). Fixed by moving body layers to the BODY style, halving GLOW layer alphas, a higher bloom
  threshold (0.22) and lower bloom intensity (0.6 High).
- F-5 Recorder pass 1 (before looks were tuned; baseline = the recorder's own sheets of the old
  look in `docs/superpowers/sdd/recorder/evidence/`): breath became a forward cone (was vertical
  columns), lightning became a big branching sky stroke plus a hand bolt (was barely visible), jets
  show exhaust cones (was none), shields have domes/walls/spheres (was rings of embers). Still too
  thin and too yellow-white everywhere: fixed in pass 3 (orange palette sampled at 0.12/0.5/0.8 of
  the ramp, patchy noise alpha, fatter crescents/ribbons/orbs, expanding kick ring).
- F-6 The charge cue's embers used the new 64 px flame tongue at a tiny scale: it reads as thin
  vertical lines on the floor ahead of the caster. The cue now uses the EMBER sprite and a fixed
  body-relative hand point (the pose-derived fist point landed ahead of the caster in sheets).
- F-7 The bloom composite read 4 full-screen textures; it now folds the levels upward at low
  resolution and adds one texture at full size.
- F-4 Measured on llvmpipe, 854x480 window, High: the glow chain costs 8.7-9.4 ms per frame
  (GPU-synchronous timing with `AVATARBENDING_VFX_PROFILE=1`, glFinish before/after), fps 39-56.

## Evidence: every fire family, read with the image tool (2026-11-30)

Recorder (`build_scripts/showcase/run_showcase.sh fire`, 37 takes, High, 1280x720, llvmpipe).
JPEG copies (70 %) in `evidence/`; full PNGs, MP4s and every take's `contact.png` /
`contact_caster.png` are in `run/showcase/` (not committed). BEFORE = the recorder's own sheets of the
old look in `docs/superpowers/sdd/recorder/evidence/` and its findings (faint streak + flat flash,
thin beam, vertical-column breath, barely visible bolt, no jet exhaust).

| Family | Sheet | Honest judgement of the AFTER sheet |
|---|---|---|
| Fire Fists | `after_fire_fists_index.jpg`, `after_fire_fists_primary_full_contact.jpg` | Hand glow grows during the hold (small but visible); the shot is an orange ball with a flame tail (still streaky at 2 blocks/tick); impact = starburst flash, sparks, a swelling ball of fire, flames on the target, then grey cartoon smoke. Reads clearly. The windup glow could be bigger. |
| Fire Stream | `after_fire_stream_index.jpg` | Was a thin beam; now a thick churning cone of fire from palm to target with a flash at the palm and an impact burst. Strong. |
| Fireball Barrage | `after_fireball_barrage_index.jpg` | Darts are small balls with streak tails and impact bursts; still the weakest projectile read at this distance. |
| Flame Knives | `after_flame_knives_index.jpg` | Blowtorch is a clear jet to the cut; the slash crescent and heat touch are small and brief (melee scale) - weak on the wide view. |
| Blazing Ring | `after_blazing_ring_index.jpg` | Sun Warrior circle is a standing ring of flame tongues. The spin kick's expanding ring and shockwave are there but the vanilla ground fires it lights dominate the frame. |
| Fire Whip | `after_fire_whip_index.jpg` | Lash is now a thick textured flame ribbon with a burning knot at the tip and a crack flash; barrage shows several lashes. Good. |
| Fire Blade | `after_fire_blade_index.jpg` | Slash is a fat orange crescent in the plane of the cut; the disc is a tilted spinning crescent ring with a trail. Good. |
| Flame Shield | `after_flame_shield_index.jpg` | Deflect = a flame dome (seen edge-on from this camera, a golden crescent); wall = layered upright flame curtain with tongues (striped when seen edge-on); sphere = see-through turning shell, glowing rim, caster visible inside. Big improvement on rings of embers. |
| Leg Forms | `after_leg_forms_index.jpg` | Dropkick drives a cone of fire; somersault leaves a flame arc; fire bomb = shockwave, dome flash, scorch, but its vanilla ground fires dominate. |
| Flame Charge | `after_flame_charge_index.jpg` | Rocket cone out of the back, blast ring, comet body while dashing, heavy impact; recoil = forward blast cone. Good. |
| Jet Propulsion | `after_jet_propulsion_index.jpg` | Was no visible exhaust; now twin jet cones at the feet, blast ring on lift-off, step bursts for air walk, a jet on the wall run. Jets are smallish at this distance. |
| Fire Breathing | `after_fire_breathing_index.jpg`, `after_fire_breathing_primary_full_contact.jpg` | Was vertical columns; now a forward cone of flame from the mouth, wider when held, the wall variant longer and lighting the ground; smokescreen is a grey cartoon cloud (thin at the edges). A few rising flame wisps linger after the breath. |
| Lightning | `after_lightning_index.jpg`, `after_lightning_primary_full_contact.jpg` | Was barely visible; now a crackling branched bolt from the fingers, a huge branched sky stroke with a white core and blue glow, a blinding flash, a ground ring and smoke. Redirect has no incoming bolt on this stage (pose only). |

Blue fire (`AVATARBENDING_SHOWCASE_BLUE=1`): `blue_*_index.jpg` (Fire Fists, Breathing, Blade,
Whip, Flame Shield sphere): every mesh, ribbon and particle follows the blue ramp. Burning targets and
ground fires stay vanilla orange (gameplay fire). The windup hand glow was orange for blue fire in
that run; fixed afterwards for the local player (other players' opt-in is not synced to clients).

Fallback, shaders off (`AVATARBENDING_VFX_NO_SHADERS=1`): `noshader_*_index.jpg` - no crash, no
bloom, meshes drawn additively with vanilla's position_color_tex shader; still readable.

Medium (the default tier): `medium_fire_breathing_index.jpg` - same shapes, less glow, more orange.

## Performance on llvmpipe (4 cores, shared machine, 1280x720)

GPU-synchronous timing of the glow chain (`AVATARBENDING_VFX_PROFILE=1`, glFinish before and after,
which itself adds cost), averaged over 5-second windows during the recorder runs:

| Tier | Chain | ms/frame (min / median / max over windows) | Recorder render fps |
|---|---|---|---|
| High | 3 levels from 1/4 + haze when hot | 6.6 / 7.8 / 15.1 (69 windows, final run) | ~19-26 (lockstep + frame grab) |
| Medium | 2 levels from 1/4, no haze | 5.7 / 6.6 / 7.1 (13 windows) | 22-27 |
| Low | off | 0 | - |

Earlier, with the first level at 1/2 and a 4-texture composite, High cost 15-25 ms at 720p; folding
the levels at low resolution and starting at 1/4 halved it. Most of what remains is fixed
full-screen work (clearing the glow buffer, one full-screen add, the haze's copy) that a real GPU
does in well under a millisecond. The recorder's own baseline (before this branch) was 24-30 render
fps for the same takes.

## Round 2: `vfx-polish` (from vfx-engine 13a2677 + dev)

Built:
- Weak families made louder: barrage darts (orb 0.3+, thicker trails), knife slash (a long-lived
  1.3+ block crescent and a thicker ribbon; heat touch gets a full windup orb and a flash), the kick
  ring (one-shot RING 2 blocks tall racing outward, brighter shockwave), leg forms (bigger somersault
  crescent, a standing ring over the fire bomb).
- Walls and rings get camera-facing flame "tongue cards" (`MeshPainter.tongues`, texture
  `textures/vfx/tongue.png`): an edge-on wall now reads as flames, not stripes.
- Windup: the hand orb grows to ~0.36; Lightning gathers with a crackling arc between the hands, a
  second arc swinging round the body, white-blue orbs at both hands and sparks
  (`ChargeEmberCue.glow`).
- Blue fire for OTHER players: `SFireLookPacket` (entity id + blue flag) sent to the player and all
  trackers whenever it changes (`FireLookSync.onSync`, hooked into `BenderCapability.sync`) and to a
  player who starts tracking someone; the client keeps it in `RemoteFireLook`. Server effects already
  carried their own ramp; this fixes the client-drawn windup cue.
- Dynamic light without a dependency: `DynamicLights` places CLIENT-ONLY vanilla light blocks in air
  cells at the brightest fire/lightning meshes (max 6, moved only when an effect crosses a block),
  picked by the pure, tested `LightPicker`; config `dynamicLights`, off at Low.
- Bug found and fixed: vertex colours above 1 (intensity-boosted alphas) wrapped around as bytes;
  `VfxDrawQueue` now clamps.
- Recorder switches (dev only): `AVATARBENDING_SHOWCASE_NIGHT=1` (midnight stage).
- `TOOLKIT.md`: the guide for element lanes.

Rulings:
- Ruling V-7: Dynamic light = client-side light blocks, not a lightmap hack. Cost if wrong: every
  light move re-lights and re-meshes one chunk section on the client (capped at 6 lights, moved per
  block crossed); a real block the server places there replaces it and is never touched.
- Ruling V-8: Ground-fire ignition timing was NOT delayed (it is gameplay, covered by GameTests);
  the ring geometry was made taller and brighter instead.

Evidence (`evidence/polish/`, read with the image tool): day sheets of barrage, knives, blazing
ring, leg forms, flame shield, fire fists, lightning, breathing; night sheets of fire fists,
breathing, knives, shield; `lightning_gathering_closeup.jpg`.
- Barrage: thicker orange trails with balls at their heads; reads as a volley now.
- Blazing ring: the kick's ring shows as tall flame tongues above the ground fire; the Sun Warrior
  ring is volumetric. Leg forms: big somersault crescent; the fire bomb's ring of tongues shows.
- Flame wall: reads as a wall of flames from the side (was stripes).
- Lightning: arcs crackle between and around the hands during the hold (close-up).
- Night: the floor round the caster, the fireball and the breath lights up (dynamic light works);
  breath and shield look their best at night.
- Still weak: the knife slash crescent lies in the slash's (mostly horizontal) plane and is seen
  nearly edge-on from the recorder camera; the heat touch is small.
- CAVEAT: every sheet in `evidence/` (both rounds) was taken BEFORE the recorder camera fix lane-air
  found (ShowcaseCamera set the angles only through ComputeCameraAngles, so billboards and particles
  faced the player's own view, not the recorder camera). Camera-facing sprites in the sheets
  (flame particles, streaks, tongue cards, orbs' billboards) were turned the wrong way; the "thin
  vertical flame columns" and some edge-on looks are likely partly that bug. Re-record after the fix.

Tests (vfx-polish 6dbde63 + ledger): `./gradlew test` 1930 tests, 0 failures. `runGameTestServer`:
all fire/VFX tests pass; 2 failures, both pre-existing on dev and outside this lane
(`BadgermoleGameTests.calmwearsoff`, `FlyingBisonGameTests.adrivenbisontakesoffclimbsthensinksandlands`):
the coordinator's own dev merge runs m13/m14 show the same two.
