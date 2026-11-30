# Water animation notes (lane water-anim)

Owner of every waterbending player clip and of `ability/water/WaterAnimations.java`.

## What exists

- 74 clips, `src/main/resources/assets/avatarbending/player_animation/water_*.json`:
  16 family windups, 11 charge loops (the families whose root has hold-L: stream, bullet, whip,
  shield, ice spear, ice prison, ice breath, spout, healing, plantbending, bloodbending) and 47
  releases, one per ability id.
- Naming: `water_<id>_<phase>`, with the `water_` prefix not doubled
  (`water_stream_the_water_windup`, `water_bullet_release`, `water_spout_charge_loop`).
- Catalog: `WaterAnimations.all()`, `entry(idOrName)`, `clips(..)`, `strikeSeconds(..)`,
  `clipId(name, phase)`, `registerAll(AnimationBinding)`. Each id: windup = family windup,
  loop = family loop (if any), release = its own clip; the root's modifier slot = its R variant's
  release (same pattern as the fire families). Strike = the beat the water leaves the palms.
- **Wiring (for the integrator, one line in `Abilities.bootstrap()`, after the water abilities):**
  `com.avatarbending.ability.water.WaterAnimations.registerAll(ANIMATIONS);`
- Source of the numbers: `build_scripts/anim_preview/water_clips.py` (poses in readable terms,
  solved by `water_rig.py` into playerAnimator channels). Regenerate:
  `cd build_scripts/anim_preview && python3 water_clips.py && python3 water_preview.py`.
  The strike table in `WaterAnimations.java` is copied from `water_clips.py`'s `strike=` values.
- Evidence: `docs/superpowers/evidence/water/anim/<clip>.jpg`, 10 frames per clip, top row
  front-left 3/4, bottom row right side, strike frame in yellow, hand paths in blue. A box
  projection of the JSON sampled the way playerAnimator samples it, not a game render.
- Test: `WaterAnimationClipTest` (roster coverage, playerAnimator parser, no orphan files,
  durations, head and legs keyed and moving, loader-known eases (>= 3 distinct; the set uses 11 besides linear),
  windup/loop/release join pose for pose, releases recover to neutral, loops seamless (modulo
  360 for the plantbending propeller), body weight moves in every release, strike inside release).

## Rulings

- Ruling: the head IS keyed in every water clip (lane rules), unlike the fire clips. playerAnimator
  then overrides the vanilla look rotation while a clip plays, so in third person the head follows
  the clip, not the mouse, for 1-2.5 s. Head motions are kept small and every release ends at 0.
  Cost if wrong: the integrator strips the `head` bone from the JSON (one script change).
- Ruling: knees are faked. Planted feet are solved so the most stretched leg touches the floor;
  the other (weighted) leg is drawn up to 2.6 px below the floor, which reads as its bent knee.
  The generator refuses a clip deeper than that. Cost if wrong: feet visibly wade into the floor.
- Ruling: Tai Chi lead/lag. Legs and body lead the arms by 2 ticks, torso by 1, head (gaze) by 1;
  plantbending and bloodbending use no lag (rigid). Strike times are the arms' beats.
- The phase-change counter (`phase_change_counter`, 2.4 s) is Pakku's three beats: rising
  Ward-off (0.55 s), drop into Squatting Whip with the palm flattening (strike 1.15 s), slide step
  forward (1.8 s). Its body slides ~5 px forward and returns during the recovery; the gameplay
  teleport/slide is the gameplay lane's.

## One-line judgement per family (from the contact strips)

1. Stream the Water: reads as Beginning Posture - arms float to chest, sink with the knees; the
   lead-hand draw is clear; the "palms turn over" detail is invisible on a rigid hand.
2. Water Bullet: the best one - weight rocks back, palms draw in low, rear leg drives a two-palm
   push; frozen variant adds a clear hip turn; snowball scoop-and-lob is playful but fine.
3. Water Whip: the circle up and the waist-driven sweep read well from the side; the finished
   Single Whip line points the lead arm almost at the 3/4 camera, so the strip under-sells it;
   the kick variant (chamber, horizontal heel, step down) reads clearly.
4. Water Shield: ball-hold, then Ward-off forearm across the chest with weight forward; the hold
   loop's circle is gentle and readable; sphere (arms overhead and out) is clear.
5. Ice Claws: hip chamber, high guard and the downward rake read; short (1.0 s) but not snappy.
6. Water Cloak: arms circle overhead and down to a guard, clearly; octopus spread is generic.
7. Ice Spear: crossed wrists on one leg, then a horizontal heel kick with arms splitting - reads
   as Turn and Strike with Heel, the clearest kick in the set.
8. Ice Prison: Brush Knee reads - hand by the ear, low sweep past the knee, high push forward;
   the hold loop is nearly static.
9. Ice Sled: Squatting Whip is the weakest Tai Chi pose: rigid legs can only make a wide forward
   lunge with a 3.6 px drop, so it reads "low lunge with a trailing hook", not a squat.
10. Ice Breath: zero arm rotation throughout; inhale/chin tuck and the exhale with head forward
    and spine leaning in read from the side; subtle from the front by design.
11. Water Spout: opposite-phase vertical arm circles are obvious in the side view (full hand
    circles) with the hips turning; drill thrust and maelstrom sweeps are readable.
12. Water Rings: waist, chest and overhead circles with the torso spiralling read in the hand
    paths; individual frames look busy; suspended rain is a slow overhead spread and freeze.
13. Phase Change: the counter's three beats are distinct (Ward-off, low lunge-squat, slide);
    the middle beat inherits the Squatting Whip limitation; root re-phase and tunnel are fine.
14. Healing: submerge and lift read; the "passes along the limb" loop is only a small drift of the
    right hand over the left because a rigid arm cannot trace a forearm.
15. Plantbending: clearly NOT Tai Chi - rigid back, full-circle propeller arms (visible as whole
    circles in the side view), knee-up stomps with head jolts, step-shield, one straight punch.
16. Bloodbending: rigid, abrupt (expo eases and step holds), claws high, leaning back against the
    pull; marionette alternates arm jerks with a body roll; reads as intended.

Least happy: ice_sled (all four clips) and the middle beat of phase_change_counter (no knees);
healing charge loop (passes too small); water_rings release frames look busy.
