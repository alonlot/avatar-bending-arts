"""Fire Whip (ability 6). Spec row: big circular arc from the shoulder, torso whipping through, real
follow-through; FA-2 (deep lunge, rear fist at the head, lead arm in a crescent low to high).
Northern Shaolin read: the windup circles the lash arm down and across, then back up and out
into the deep lunge with the torso wound; the hold breathes. The release first cocks back for 0.4 s (the anticipation), then drives the arm through
low-forward and up across the body three ticks after the strike beat (the lash's EXTEND_TICKS),
and the torso keeps whipping on past the strike before a long recovery. The barrage throws both
arms out in a wide V, sweeps them in across and throws a second, wider V.

Amplitudes follow the in-game recording ruling (poses read MILD in game): bow stances with leg
pitch (lead about -40, rear about +35) plus roll, torso yaw 35-50 and pitch 10-20 on strikes,
head offsets 15-25 degrees on the key beats, full arm extension and chamber."""
from rig import Clip, Pose, NEUTRAL


def bow(lead, rear, r):
    """Left-lead bow stance; the foot with the larger lift floats by under 1 px."""
    return {"ll": (-lead, 0, -r), "rl": (rear, 0, r)}


WOUND = Pose(ra=(70, 35, 25), la=(-152, 0, -32), torso=(6, 45, 0), head=(6, 20, 0), **bow(38, 34, 13))

WINDUP = Clip("fire_whip_windup", 0.9, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # the circle starts: the lash arm swings down and across the body, the stance sinks
    (0.35, Pose(ra=(-24, -50, 0), la=(-62, 24, 0), torso=(10, -20, 0), head=(18, -16, 0), **bow(18, 16, 8)),
     {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # ...and back up and out behind the shoulder as the torso winds
    (0.65, WOUND.but(ra=(80, 40, 30), la=(-158, 0, -36), torso=(4, 50, 0), head=(4, 24, 0), **bow(40, 35, 14)),
     "easeInOutSine"),
    (0.9, WOUND, None),
])

LOOP = Clip("fire_whip_charge_loop", 1.0, [
    (0.0, WOUND, "easeInOutSine"),
    (0.5, WOUND.but(ra=(76, 38, 30), la=(-146, 0, -36), torso=(9, 40, 0), head=(10, 14, 4), **bow(39, 35, 14)),
     "easeInOutSine"),
    (1.0, WOUND, None),
], loop=True)

LOW = Pose(ra=(-38, 16, 0), la=(-142, 0, -32), torso=(10, 4, 0), head=(14, 2, 0), **bow(40, 35, 15))
CRACK = Pose(ra=(-145, -60, 0), la=(-138, 0, -32), torso=(14, -45, 0), head=(18, -22, 0), **bow(42, 37, 15))
FOLLOW = CRACK.but(ra=(-92, -92, 0), la=(-70, 30, -10), torso=(18, -66, 0), head=(14, -28, 0), **bow(44, 38, 16))

# The strike beat of the release (seconds): the server spawns the lash here (FireWhip.STRIKE_SECONDS)
# and the arm sweeps through low -> across over the next three ticks (the lash's unfurl).
COCK = Pose(ra=(112, 52, 36), la=(-160, 0, -38), torso=(10, 58, 0), head=(8, -12, 0), **bow(34, 40, 15))

RELEASE = Clip("fire_whip_release", 1.6, [
    # anticipation: the lash arm loads far back behind the shoulder, the torso winds further, the weight
    # sinks onto the rear leg and the head turns to the target (Northern Shaolin: cock, then explode)
    (0.0, WOUND, {"*": "easeInOutSine", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    # the strike: the arm accelerates from behind the shoulder; the torso snaps first
    (0.4, COCK, {"*": "easeInQuad", "torso": "easeOutExpo", "head": "easeOutExpo"}),
    (0.5, LOW, "linear"),
    (0.55, CRACK, {"*": "easeOutCirc", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # follow-through: the torso whips on past the strike, the arm carries across and down
    (0.75, FOLLOW, "easeInOutSine"),
    # recoil: the head snaps back up as the body unwinds
    (1.1, FOLLOW.but(ra=(-52, -50, 0), la=(-30, 10, -6), torso=(8, -30, 0), head=(-8, -10, 0), **bow(28, 25, 10)),
     "easeInOutCubic"),
    (1.6, NEUTRAL, None),
])

V1 = Pose(ra=(-90, 45, 0), la=(-90, -45, 0), torso=(12, -20, 0), head=(16, -6, 0), **bow(40, 35, 18))

BARRAGE = Clip("fire_whip_barrage_release", 1.1, [
    (0.0, WOUND, {"*": "easeOutExpo", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.15, V1, "easeInOutSine"),
    # the arms sweep in across each other...
    (0.3, V1.but(ra=(-80, -24, 0), la=(-80, 24, 0), torso=(10, 18, 0), head=(18, 10, 0), **bow(36, 32, 15)),
     {"*": "easeOutExpo", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # ...and lash out in a second, wider V
    (0.45, V1.but(ra=(-96, 62, 0), la=(-96, -62, 0), torso=(14, -14, 0), head=(-6, 0, 0), **bow(42, 37, 20)),
     {"*": "easeInOutSine", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.7, V1.but(ra=(-60, 32, 0), la=(-60, -32, 0), torso=(6, -6, 0), head=(4, -2, 0), **bow(24, 22, 10)),
     "easeInOutCubic"),
    (1.1, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, BARRAGE]}]
