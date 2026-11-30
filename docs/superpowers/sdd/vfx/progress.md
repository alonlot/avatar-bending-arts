# SDD ledger: VFX engine upgrade

Branch `vfx-engine` from `dev` 71fb403, dev c747596 (recorder) merged in (cloud session, Linux,
llvmpipe). Plan: `plan.md`.

## Resume point

Pieces 1-7 built and committed (toolkit, spec parts, textures, renderer core, bloom/haze, particles,
shake/decals). Piece 8 (fire re-skin) has a first pass on all 13 families' `*Vfx` builders.
NEXT: run `./gradlew test` and fix the fire `*VfxTest`s that assumed the old emitter-only specs,
then record every fire family with the recorder (`build_scripts/showcase/run_showcase.sh fire`),
read each `run/showcase/<family>/index.png` / `contact.png`, iterate on the look, then GameTests.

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
