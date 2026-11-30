"""Fire Fists (ability 1). Fire spec: "Bow stance, hip rotation drives a straight corkscrew punch,
off-hand chambered at the ribs, sharp snap-back. Charged: both fists chamber at the waist in a deep
horse stance". Northern Shaolin read: the classic horse-to-bow punch (ma bu -> gong bu chong quan).
The windup gathers (both fists press down across the belly, chin down), then snaps both fists back
to the waist in a deep horse stance with the hips wound back; the charge loop breathes in that
horse stance; the release pivots the hips into a left-lead bow stance, the right fist corkscrews
out straight (full extension and the 90 deg twist exactly on STRIKE_SECONDS = 0.2 s, the hip
peaking one tick earlier), the off-hand pulls back at the ribs as a counter, then a sharp
easeOutExpo snap-back to the chamber and a long settle to neutral.

THIS FILE HAS A JAVA MIRROR: com.avatarbending.ability.fire.FireFistsAnimation (used by FistAnchor
and the charge embers) and the Python preview mirror build_scripts/anim_preview/fire_fists_pose.py.
FireFistsClipDriftTest plays the generated JSON through playerAnimator and compares it with the
Java on every channel the mirror models (arms, torso yaw, legs, body height, shoulders); head and
torso pitch are cosmetic (they do not move the fist) and are pinned from the JSON by
FireFistsClipTest. Change a number here -> change it in both mirrors (the drift test fails otherwise).
Arms and torso share one ease per key (so the shoulder keys, which ride on the arm ease, track the
torso yaw); legs and body share another; the head has its own.
"""
from rig import Clip, Pose, NEUTRAL

WINDUP_SECONDS = 0.8
CHARGE_LOOP_SECONDS = 1.5
RELEASE_SECONDS = 1.0
STRIKE_SECONDS = 0.2

CHAMBER_PITCH = 22     # fist at the waist, elbow behind the body
CHAMBER_ROLL = 5       # outward, so the fist clears the thigh
HORSE_ROLL = 32        # deep horse stance: legs splayed, body dropped by the sole lift
HORSE_BREATH_ROLL = 35
BOW_PITCH = 32         # bow stance: lead (left) leg forward, rear (right) leg back
BOW_ROLL = 8           # and a little width
WOUND_YAW = 15         # torso JSON yaw: + = right shoulder drawn back (hips wound)


def legs(pitch, roll):
    """(right_leg, left_leg) for a left-lead bow (pitch > 0) or a horse stance (pitch 0)."""
    return (pitch, 0, roll), (-pitch, 0, -roll)


def ease(arms, lower, head):
    return {"*": arms, "right_leg": lower, "left_leg": lower, "body": lower, "head": head}


def pose(ra, la, torso, leg_pitch, leg_roll, head):
    rl, ll = legs(leg_pitch, leg_roll)
    return Pose(ra=ra, la=la, torso=torso, rl=rl, ll=ll, head=head)


GATHER = pose((-40, 0, -15), (-40, 0, 15), (4, 0, 0), 0, 16, (10, 0, 0))
SNAP = pose((26, 0, 6), (26, 0, -6), (2, WOUND_YAW, 0), 0, 33, (3, 0, 0))
HOLD = pose((CHAMBER_PITCH, 0, CHAMBER_ROLL), (CHAMBER_PITCH, 0, -CHAMBER_ROLL), (3, WOUND_YAW, 0),
            0, HORSE_ROLL, (6, 0, 0))

WINDUP = Clip("fire_fists_windup", WINDUP_SECONDS, [
    (0.0, NEUTRAL, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # gather: fists press down and cross at the belly, the feet slide apart, the chin drops
    (0.3, GATHER, ease("easeOutExpo", "easeOutCubic", "easeOutCubic")),
    # snap: both fists rip back to the waist, the horse stance drops deep, the hips wind back
    (0.55, SNAP, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.8, HOLD, None),
])

BREATH = pose((26, 0, CHAMBER_ROLL), (26, 0, -CHAMBER_ROLL), (4, WOUND_YAW + 2, 0), 0, HORSE_BREATH_ROLL, (4, 0, 0))
LOOP = Clip("fire_fists_charge_loop", CHARGE_LOOP_SECONDS, [
    (0.0, HOLD, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.75, BREATH, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.5, HOLD, None),
], loop=True)

OFF = (28, 0, -CHAMBER_ROLL)      # the off-hand pulls back at the ribs as the punch goes out
RELEASE = Clip("fire_fists_release", RELEASE_SECONDS, [
    (0.0, HOLD, ease("easeOutExpo", "easeOutExpo", "easeOutCubic")),
    # the hips start to turn, the feet pivot from the horse toward the bow stance
    (0.1, pose((-75, 0, 0), (26, 0, -CHAMBER_ROLL), (5, -10, 0), 18, 6, (8, 0, 0)),
     ease("easeOutCirc", "easeOutCirc", "easeOutCirc")),
    # the hip peaks one tick before the arm: the body drives the fist
    (0.15, pose((-86, 0, 60), OFF, (8, -30, 0), 30, BOW_ROLL, (10, 0, 0)),
     ease("easeOutCirc", "easeOutCirc", "easeOutCirc")),
    # STRIKE: full extension, the corkscrew complete, chin tucked behind the fist
    (STRIKE_SECONDS, pose((-90, 0, 90), (30, 0, -CHAMBER_ROLL), (8, -28, 0), BOW_PITCH, BOW_ROLL, (11, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.35, pose((-88, 0, 90), OFF, (8, -26, 0), BOW_PITCH, BOW_ROLL, (10, 0, 0)),
     ease("easeInCubic", "easeInOutSine", "easeInOutSine")),
    # untwist at full reach (the fist stays on its line), then the sharp snap-back
    (0.45, pose((-84, 0, 0), (26, 0, -CHAMBER_ROLL), (6, -20, 0), BOW_PITCH, BOW_ROLL, (8, 0, 0)),
     ease("easeOutExpo", "easeInOutSine", "easeOutCubic")),
    (0.6, pose((20, 0, CHAMBER_ROLL), (CHAMBER_PITCH, 0, -CHAMBER_ROLL), (4, -5, 0), BOW_PITCH, BOW_ROLL, (4, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.0, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE], "signature": False}]
