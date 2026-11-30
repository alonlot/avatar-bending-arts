"""Fire Fists (ability 1). Fire spec: "Bow stance, hip rotation drives a straight corkscrew punch,
off-hand chambered at the ribs, sharp snap-back. Charged: both fists chamber at the waist in a deep
horse stance". Northern Shaolin read: the classic horse-to-bow punch (ma bu -> gong bu chong quan).
The windup gathers (both fists press down across the belly, chin down), then snaps both fists back
to the waist in a deep horse stance with the hips wound back; the charge loop breathes in that
horse stance; the release pivots the hips into a left-lead bow stance, the right fist corkscrews
out straight (full extension and the 90 deg twist exactly on STRIKE_SECONDS = 0.2 s, the hip
peaking one tick earlier), the off-hand pulls back at the ribs as a counter, the head snaps back with
the recoil, then a sharp
easeOutBack snap-back (overshooting the chamber) and a long settle to neutral. Sized big for the game
camera (coordinator ruling: renderer-sized poses read mild in game): bow -40/+35 with roll 15, hip
turn 65 deg, chin tuck 22.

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

# Sized for the game camera (coordinator's in-game measurements: poses that look fine in the box
# renderer read MILD in game), so every number here is deliberately large.
CHAMBER_PITCH = 30     # full chamber: fist at the waist, elbow well behind the body
CHAMBER_ROLL = 5       # outward, so the fist clears the thigh (and the corkscrew stays straight)
OFF_PULL = 36          # the off-hand rips back at the ribs as the punch goes out
HORSE_ROLL = 32        # deep horse stance: legs splayed, body dropped by the sole lift
HORSE_BREATH_ROLL = 35
BOW_REAR = (35, 0, 15)     # bow stance: rear (right) leg back, plus width
BOW_LEAD = (-40, 0, -15)   # lead (left) leg well forward, plus width
WOUND_YAW = 20         # torso JSON yaw: + = right shoulder drawn back (hips wound)


def horse(roll):
    return (0, 0, roll), (0, 0, -roll)


def ease(arms, lower, head):
    return {"*": arms, "right_leg": lower, "left_leg": lower, "body": lower, "head": head}


def pose(ra, la, torso, legs, head):
    rl, ll = legs
    return Pose(ra=ra, la=la, torso=torso, rl=rl, ll=ll, head=head)


BOW = (BOW_REAR, BOW_LEAD)
GATHER = pose((-45, 0, -18), (-45, 0, 18), (8, 0, 0), horse(18), (20, 0, 0))
SNAP = pose((34, 0, 6), (34, 0, -6), (2, WOUND_YAW + 2, 0), horse(34), (-8, 0, 0))
HOLD = pose((CHAMBER_PITCH, 0, CHAMBER_ROLL), (CHAMBER_PITCH, 0, -CHAMBER_ROLL), (4, WOUND_YAW, 0),
            horse(HORSE_ROLL), (12, 0, 0))

WINDUP = Clip("fire_fists_windup", WINDUP_SECONDS, [
    (0.0, NEUTRAL, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # gather: fists press down and cross at the belly, the feet slide apart, the eyes drop to the hands
    (0.3, GATHER, ease("easeOutBack", "easeOutCubic", "easeOutExpo")),
    # snap: both fists rip back to the waist (overshoot), the horse stance drops deep, the hips
    # wind back, the eyes snap up to the target
    (0.55, SNAP, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.8, HOLD, None),
])

BREATH = pose((35, 0, CHAMBER_ROLL), (35, 0, -CHAMBER_ROLL), (6, WOUND_YAW + 4, 0), horse(HORSE_BREATH_ROLL), (6, 0, 0))
LOOP = Clip("fire_fists_charge_loop", CHARGE_LOOP_SECONDS, [
    (0.0, HOLD, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.75, BREATH, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.5, HOLD, None),
], loop=True)

RELEASE = Clip("fire_fists_release", RELEASE_SECONDS, [
    (0.0, HOLD, ease("easeOutExpo", "easeOutExpo", "easeOutExpo")),
    # the hips start to turn, the feet pivot from the horse toward the bow stance
    (0.1, pose((-75, 0, 0), (32, 0, -CHAMBER_ROLL), (8, -15, 0), ((20, 0, 10), (-22, 0, -10)), (16, 0, 0)),
     ease("easeOutCirc", "easeOutCirc", "easeOutCirc")),
    # the hip peaks one tick before the arm: the body drives the fist
    (0.15, pose((-86, 0, 60), (OFF_PULL, 0, -CHAMBER_ROLL), (14, -45, 0), ((33, 0, 14), (-38, 0, -14)), (20, 0, 0)),
     ease("easeOutCirc", "easeOutCirc", "easeOutCirc")),
    # STRIKE: full extension, the corkscrew complete, chin tucked hard behind the fist
    (STRIKE_SECONDS, pose((-90, 0, 90), (38, 0, -CHAMBER_ROLL), (16, -42, 0), BOW, (22, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.35, pose((-88, 0, 90), (OFF_PULL, 0, -CHAMBER_ROLL), (15, -40, 0), BOW, (20, 0, 0)),
     ease("easeInCubic", "easeInOutSine", "easeOutExpo")),
    # untwist at full reach (the fist stays on its line), the head snaps back with the recoil,
    # then the sharp snap-back of the fist to the chamber (overshooting it)
    (0.45, pose((-84, 0, 0), (32, 0, -CHAMBER_ROLL), (10, -32, 0), BOW, (-8, 0, 0)),
     ease("easeOutBack", "easeInOutSine", "easeOutCubic")),
    (0.6, pose((CHAMBER_PITCH, 0, CHAMBER_ROLL), (CHAMBER_PITCH, 0, -CHAMBER_ROLL), (6, -8, 0), BOW, (6, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.0, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE], "signature": False}]
