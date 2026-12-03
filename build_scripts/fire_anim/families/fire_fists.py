"""Fire Fists (ability 1). Fire spec: "Bow stance, hip rotation drives a straight corkscrew punch,
off-hand chambered at the ribs, sharp snap-back. Charged: both fists chamber at the waist in a deep
horse stance". Northern Shaolin read: the classic horse-to-bow punch (ma bu -> gong bu chong quan).
The windup gathers (both fists press down across the belly, chin down), then snaps both fists back
to the waist in a deep horse stance with the hips wound back; the charge loop breathes in that
horse stance; the release pivots the hips into a left-lead bow stance, the right fist corkscrews
out straight (full extension and the 90 deg twist exactly on STRIKE_SECONDS = 0.3 s = 6 ticks after a 0.2 s cock-back, the tick the server spawns the fireball; the hip
peaking one tick earlier), the off-hand pulls back at the ribs as a counter, the head snaps back with
the recoil, then a sharp
easeOutBack snap-back (overshooting the chamber) and a long settle to neutral. Sized big for the game
camera (coordinator ruling: renderer-sized poses read mild in game): bow -40/+35 with roll 15, hip
turn 65 deg, chin tuck 22. A cast at full charge plays fire_fists_charged_release instead (the
server broadcasts CHARGED_RELEASE; AnimationBinding.releasePhase): the double-palm thrust from the
same horse-stance chamber, on a 2-tick strike after a 0.3 s cock-back (see CHARGED_STRIKE_SECONDS).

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
RELEASE_SECONDS = 1.2
STRIKE_SECONDS = 0.3
CHARGED_RELEASE_SECONDS = 1.5
CHARGED_STRIKE_SECONDS = 0.4  # both palms fully out; the server spawns the charged blast here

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

# The strike lands in TWO ticks (STRIKE_SECONDS = 0.1): the server spawns the fireball on that same
# tick (FireFists.LAUNCH_DELAY_TICKS), so the fireball appears as the fist reaches full extension.
RELEASE = Clip("fire_fists_release", RELEASE_SECONDS, [
    (0.0, HOLD, ease("easeOutCubic", "easeInOutSine", "easeInOutSine")),
    # COCK-BACK (the show's 0.3 s windup): the striking arm is drawn back past the head, the other hand
    # thrust forward with an open palm, the hips wound further, the stance sunk
    (0.2, pose((70, 0, 8), (-55, 0, -8), (6, WOUND_YAW + 18, 0), horse(40), (8, -16, 0)),
     ease("easeOutExpo", "easeOutExpo", "easeOutExpo")),
    # one tick before the strike: the hip has already whipped round (it leads the arm by a tick), the
    # feet pivot from the horse into the bow stance, the fist is nearly out
    (0.25, pose((-78, 0, 0), (OFF_PULL, 0, -CHAMBER_ROLL), (14, -45, 0), ((30, 0, 12), (-34, 0, -12)), (18, 0, 0)),
     ease("easeOutCirc", "easeOutCirc", "easeOutCirc")),
    # STRIKE: full extension, the corkscrew complete, chin tucked hard behind the fist
    (STRIKE_SECONDS, pose((-90, 0, 90), (38, 0, -CHAMBER_ROLL), (16, -42, 0), BOW, (22, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.45, pose((-88, 0, 90), (OFF_PULL, 0, -CHAMBER_ROLL), (15, -40, 0), BOW, (20, 0, 0)),
     ease("easeInCubic", "easeInOutSine", "easeOutExpo")),
    # untwist at full reach (the fist stays on its line), the head snaps back with the recoil,
    # then the sharp snap-back of the fist to the chamber (overshooting it)
    (0.55, pose((-84, 0, 0), (32, 0, -CHAMBER_ROLL), (10, -32, 0), BOW, (-8, 0, 0)),
     ease("easeOutBack", "easeInOutSine", "easeOutCubic")),
    (0.7, pose((CHAMBER_PITCH, 0, CHAMBER_ROLL), (CHAMBER_PITCH, 0, -CHAMBER_ROLL), (6, -8, 0), BOW, (6, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (RELEASE_SECONDS, NEUTRAL, None),
])

# The fully charged blast (spec: "both fists chamber at the waist in a deep horse stance, then a
# double-palm thrust"; pose doc FA-4): from the same horse-stance chamber a 0.3 s cock-back (the fists
# draw tight to the waist, the hips wind further, the stance sinks, the head turns to the target), then
# the hips snap square and BOTH palms drive straight out on CHARGED_STRIKE_SECONDS (2 ticks later), the
# stance sinks deeper, the chin tucks; the blast kicks both arms up (recoil), the push is held, then
# both fists rip back and settle.
CHARGED_RELEASE = Clip("fire_fists_charged_release", CHARGED_RELEASE_SECONDS, [
    (0.0, HOLD, ease("easeOutCirc", "easeOutCirc", "easeInOutSine")),
    (0.3, pose((44, 0, 8), (44, 0, -8), (6, WOUND_YAW + 18, 0), horse(40), (8, -16, 0)),
     ease("easeOutExpo", "easeOutExpo", "easeOutExpo")),
    (0.35, pose((-72, 0, 0), (-72, 0, 0), (14, 6, 0), horse(34), (18, 0, 0)),
     ease("easeOutCirc", "easeOutCirc", "easeOutCirc")),
    (CHARGED_STRIKE_SECONDS, pose((-92, 0, 0), (-92, 0, 0), (20, 0, 0), horse(36), (22, 0, 0)),
     ease("easeOutBack", "easeInOutSine", "easeOutExpo")),
    # the blast kicks both arms up and rocks the head back
    (0.5, pose((-106, 0, 0), (-106, 0, 0), (12, 0, 0), horse(36), (-4, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # the push is held, leaning back in
    (0.75, pose((-94, 0, 0), (-94, 0, 0), (16, 0, 0), horse(35), (14, 0, 0)),
     ease("easeOutBack", "easeInOutSine", "easeOutCubic")),
    # both fists rip back to the waist (overshooting the chamber)
    (0.95, pose((CHAMBER_PITCH, 0, CHAMBER_ROLL), (CHAMBER_PITCH, 0, -CHAMBER_ROLL), (6, 8, 0), horse(30), (6, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (CHARGED_RELEASE_SECONDS, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, CHARGED_RELEASE], "signature": False}]
