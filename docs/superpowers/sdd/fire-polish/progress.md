# Lane fire-polish: progress

Branch `lane-fire` (from origin/dev). Owner: fire animations, deferred fire items (Ran/Shaw rite,
awakening / dancing_dragon.complete cues, ran_shaw_roar), fire shouts, the FireBreathing flake.
Not owned: client/vfx/*, ConstructRenderers, particle textures, shaders (vfx-engine lane).

## Resume point
- Foundation committed: clip generator `build_scripts/fire_anim/` (rig.py, build_fire_clips.py,
  render_clips.py box-model contact sheets, gradle_slot.sh lock), `AdditiveHeadModifier`,
  `FireClipStyleTest` (style oracle), Lightning family redone (LightningClipTest updated).
- Next: 12 remaining families via sub-agents; sounds; rite; flake.

## Rulings
- Ruling: head keys are an OFFSET added to the look direction (`AdditiveHeadModifier`, first
  modifier of the bending layer), not an absolute pose. Cost if wrong: during a clip the head
  would ignore mouse look (frozen head on long charge loops).
- Ruling: all fire clips are generated from Python pose modules; hand edits to the JSON are lost on
  the next generation. Cost if wrong: one more tool to learn; gain: shoulder offsets, sole height
  and seams are correct by construction.
- Ruling: long anticipation lives in the WINDUP (it plays while the server charges), never before
  the strike in a RELEASE: the server resolves damage at cast time and the client VFX is delayed
  only by STRIKE_SECONDS. Releases snap to the strike in 2-4 ticks, then a long follow-through.
- Ruling: overshoot eases (Back/Elastic/Bounce) are never used on legs/body (the generator swaps
  them to easeOutCubic): an overshoot would push a sole through the ground between keys.
- Ruling (Lightning): the release now POINTS the lead arm down the bolt's line (the lane brief's
  "finger-point") in FA-7's side lunge, instead of FA-7's arm raised straight up.

## Evidence
- No recorder branch yet (checked origin at start). Box-model sheets from render_clips.py are the
  interim check; they re-implement the loader's rig math, they are not the game's renderer.
