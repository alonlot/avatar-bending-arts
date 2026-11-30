# Lane fire-polish: progress

Branch `lane-fire` (from origin/dev). Owner: fire animations, deferred fire items (Ran/Shaw rite,
awakening / dancing_dragon.complete cues, ran_shaw_roar), fire shouts, the FireBreathing flake.
Not owned: client/vfx/*, ConstructRenderers, particle textures, shaders (vfx-engine lane).

## Resume point
- Foundation committed: clip generator `build_scripts/fire_anim/` (rig.py, build_fire_clips.py,
  render_clips.py box-model contact sheets, gradle_slot.sh lock), `AdditiveHeadModifier`,
  `FireClipStyleTest` (style oracle), Lightning family redone (LightningClipTest updated).
- Sounds committed (69b8a1e): 4 ElevenLabs world cues (ran_shaw_roar, ran_shaw_rainbow_fire,
  awakening, dancing_dragon_complete; 70 credits, each once, manifest merged: 48 cues / 443 credits
  total); `awakening` and `dancing_dragon.complete` play them instead of layered vanilla. 4 Fish Audio
  kiai shouts (one per signature move, one voice), `FireShouts` on the VOICE channel.
- Flake: the netherrack-floor fix (69b8a1e) was WRONG: the test still failed on netherrack, and
  vanilla burnout cannot explain a miss 7 ticks after the cast (fire's first scheduled tick is 30+
  ticks away). Now the check is keyed to the breaths' own age (both >= FRONT_TICKS + 3) instead of
  the test tick count, stone floor restored; the failure message now prints the wall's age so a
  recurrence is diagnosable. Hypothesis (unproven): a construct in a fresh test plot starts ticking
  late. Verify by repeated GameTest runs.
- Rite GameTests (4) and the altar template test PASSED in the first full GameTest run (19:01).
  FireLoopGameTests' delayed-layer test used `awakening` (3 layers) as its fixture; moved to
  `eternal_flame.feed` (2 + 1 delayed), same proof.
- Ran and Shaw rite written: `DragonOfferingAltarBlock` (placed by generate_sun_warrior_ruins.py at
  the bridge centre), `RanShawRite` + `RanShawChoreography`, `SunDragonEntity` + `SunDragonRenderer`
  (box-built serpent, client trail), RanShawRiteGameTests, RanShawChoreographyTest, altar template test.
- Animation families: 4 sub-agents in worktrees (fists/stream/barrage; knives/blade/whip/shield;
  ring/legs/charge; breathing/jet). Merge their commits, then full test + GameTests + evidence.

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

- Ruling (rite): the offering is judged when the breath begins (tick 200): blessed if the offerer
  still carries a burning Eternal Flame within 4 blocks of the altar. Blessed: the flame is consumed,
  Fire Resistance 5 min, Regeneration II 30 s, a persistent `avatarbending:ran_shaw_blessed` mark
  (no ability unlock: canon's reward is understanding, and Master tier already comes from the
  Dancing Dragon). Rejected: set on fire 4 s. Cost if wrong: a balance tweak in RanShawRite only.
- Ruling (rite): dragons are scripted entities (no AI, never saved); a restart mid-rite ends it with
  no outcome and the flame kept. Cost if wrong: a player loses nothing.
- Ruling (shouts): Fish Audio balance is small and shared (coordinator), so 4 shouts in ONE generic
  voice (a public model with a generic name, not a character or celebrity clone). Players mute them
  with the vanilla Voice/Speech slider. The first request failed 401 "Token expired" before the new
  key reached the proxy; it cost nothing and is not in the manifest.
- Ruling (sound test): `ran_shaw_rainbow_fire` is 4.0 s; FireSoundAssetsTest allows 4.1 s for the
  `ran_shaw_*` world cues only (still far from needing streaming).

## Evidence
- No recorder branch yet (checked origin at start). Box-model sheets from render_clips.py are the
  interim check; they re-implement the loader's rig math, they are not the game's renderer.

### Lightning (recorded in game, 2026-11-30 19:14; evidence/fire/lightning_*.jpg)
Before: the windup is one arm swinging up and forward, the release is a small side step, the head
never moves. After pass 1: the circular sweep (out, overhead, crossing down) and the point with the
rear arm flung back both read, but the stance barely showed from the recorder camera and the head
motion was invisible. So pass 2 raised every amplitude: stance roll to +-24..32 plus leg pitch in the
lunge, torso yaw 45-50, head offsets 15-28. Pass 2 judgement: the inhale (head tipping back with the
arms overhead) and the lunge, with one long line from the rear hand to the pointing hand reached 3 ticks
after release, read at a glance; the recoil is visible. Still weak: the hold's horse stance is hard to see
from the rear 3/4 camera, and the redirect stance moves only the head and torso while the crossed guard is
held, as the test requires (the recording ends before the 2.5 s recovery). Lesson sent to all
sub-agents: values that look right in render_clips.py read as about half as strong in game.
