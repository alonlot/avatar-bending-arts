# lane-anim-head progress

## Cause (verified with javap on the patched playerAnimator jar and a sweep of all 308 clips)
playerAnimator's `AnimationApplier.updatePart` writes head, torso (vanilla `body`), arms and legs as
independent sibling ModelParts. The torso pivots at the NECK (default pos 0,0,0), so the head pivot already
sits on the neck in 298 clips; the brief's "head has no follow position" was not the cause there. What breaks:
- head rotation never follows the torso (vanilla look + clip offset, AdditiveHeadModifier): relative
  head/torso turn up to 95 deg twist (blazing_ring_release) and 48 deg chin-up (jet_propulsion_flight_hold);
  the head box pivots at its base, so a large tilt lifts its base off the torso: "floats above/beside".
- 10 clips key a head position (fire_breathing_* up to 7 px, energy_slump 9 px): head off the neck.
- arms: 104 clips put a shoulder > 1 px from the rotated torso (up to 4.6 px, air clips).
- legs: 134 clips put a hip > 1 px from the rotated torso (up to 7.9 px, fire clips: torso lean swings the hips).

## Fix
`client/anim/RigAttachment` (pure math, renderer-identical Rz*Ry*Rx, y down) runs after the clip pose:
head on the neck; head rotation relative to the torso limited (twist 60, chin-up 25, chin-down 40, side tilt
15 deg, swing-twist); shoulders and hips pulled to within 1 px of the rotated torso; all parts shifted so the
lowest sole stays where it was. Players: `RigPlayerModel` (vanilla PlayerRenderer model swapped at AddLayers
by reflection, field f_115290_, logs a warning on failure), runs only while the bending layer is active.
NPCs: `NpcPlayerModel` after `NpcAnimDriver.apply`.
Ruling: neck limits clamp the look while a bending clip plays (looking 60 deg down stops at 40 past the
torso) - cost if wrong: aim reads slightly less; raise the constants.

## Guard
`RigAttachmentTest`: every clip sampled with the library every 2 ticks x 5 looks; head on neck, limbs within
1 px, neck limits, sole kept: 0 violations. `rawLibraryPoseDetachesTheOwnersClips` shows the same metric fails
on the raw (dev) pose for blazing_ring_release and jet_propulsion_flight_hold.

## Evidence (re-recorded, trailer look, 10 fps from release -0.5 s to +1.5 s)
`docs/superpowers/evidence/anim-head/{blazing_ring,jet_propulsion,fire_stream,earthquake_stomp,air_scooter}.jpg`.
Judgement: in every frame of all five takes the head sits on the neck, the arms on the shoulders and the legs at
the hips; the jet flight head now lies in line with the horizontal body (was upright and off the shoulders),
blazing ring's crouch-spin head stays on the twisted torso. PASS for attachment.

## Resume point
Done; READY sent. Open: none. Trailer v2 can be cut from fresh takes.
