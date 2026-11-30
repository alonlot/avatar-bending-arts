"""Fire Whip (ability 6). Spec row: big circular arc from the shoulder, torso whipping through, real
follow-through; FA-2 (deep lunge, rear fist at the head, lead arm in a crescent low to high).
Northern Shaolin read: the windup circles the lash arm down and across, then back up and out
into the deep lunge with the torso wound; the hold breathes. The release drives the arm through
low-forward and up across the body by tick 3 (the lash's EXTEND_TICKS, the full-length beat),
and the torso keeps whipping on past the strike before a long recovery. The barrage throws both
arms out in a wide V, sweeps them in across and throws a second, wider V."""
from rig import Clip, Pose, NEUTRAL


def bow(p, r):
    """Left-lead bow stance with equal sole lift on both legs."""
    return {"ll": (-p, 0, -r), "rl": (p, 0, r)}


WOUND = Pose(ra=(55, 30, 20), la=(-150, 0, -30), torso=(4, 35, 0), head=(4, 10, 0), **bow(34, 12))

WINDUP = Clip("fire_whip_windup", 0.9, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # the circle starts: the lash arm swings down and across the body, the stance sinks
    (0.35, Pose(ra=(-22, -40, 0), la=(-60, 20, 0), torso=(6, -12, 0), head=(8, -8, 0), **bow(16, 8)),
     {"*": "easeOutCubic", "left_arm": "easeOutBack"}),
    # ...and back up and out behind the shoulder as the torso winds
    (0.65, WOUND.but(ra=(68, 36, 28), la=(-156, 0, -34), torso=(2, 40, 0), head=(2, 12, 0), **bow(36, 13)),
     "easeInOutSine"),
    (0.9, WOUND, None),
])

LOOP = Clip("fire_whip_charge_loop", 1.0, [
    (0.0, WOUND, "easeInOutSine"),
    (0.5, WOUND.but(ra=(62, 34, 26), la=(-146, 0, -34), torso=(6, 31, 0), head=(6, 7, 2), **bow(36, 13)),
     "easeInOutSine"),
    (1.0, WOUND, None),
], loop=True)

LOW = Pose(ra=(-38, 14, 0), la=(-142, 0, -30), torso=(6, 2, 0), head=(8, 0, 0), **bow(40, 14))
CRACK = Pose(ra=(-132, -46, 0), la=(-138, 0, -30), torso=(8, -32, 0), head=(10, -12, 0), **bow(40, 14))
FOLLOW = CRACK.but(ra=(-96, -76, 0), la=(-70, 28, -10), torso=(12, -56, 0), head=(9, -18, 0), **bow(42, 15))

RELEASE = Clip("fire_whip_release", 1.2, [
    # the arm accelerates from behind the shoulder; the torso snaps first
    (0.0, WOUND, {"*": "easeInQuad", "torso": "easeOutExpo", "head": "easeOutExpo"}),
    (0.1, LOW, "linear"),
    (0.15, CRACK, {"*": "easeOutCirc", "right_arm": "easeOutBack"}),
    # follow-through: the torso whips on past the strike, the arm carries across and down
    (0.35, FOLLOW, "easeInOutSine"),
    (0.7, FOLLOW.but(ra=(-52, -44, 0), la=(-30, 10, -6), torso=(6, -26, 0), head=(5, -8, 0), **bow(26, 10)),
     "easeInOutCubic"),
    (1.2, NEUTRAL, None),
])

V1 = Pose(ra=(-90, 40, 0), la=(-90, -40, 0), torso=(6, -12, 0), head=(6, -4, 0), **bow(30, 16))

BARRAGE = Clip("fire_whip_barrage_release", 1.1, [
    (0.0, WOUND, {"*": "easeOutExpo"}),
    (0.15, V1, "easeInOutSine"),
    # the arms sweep in across each other...
    (0.3, V1.but(ra=(-80, -18, 0), la=(-80, 18, 0), torso=(6, 10, 0), head=(8, 4, 0), **bow(28, 14)),
     {"*": "easeOutExpo"}),
    # ...and lash out in a second, wider V
    (0.45, V1.but(ra=(-96, 56, 0), la=(-96, -56, 0), torso=(8, -8, 0), head=(4, 0, 0), **bow(34, 18)),
     {"*": "easeInOutSine", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.7, V1.but(ra=(-60, 30, 0), la=(-60, -30, 0), torso=(5, -4, 0), head=(3, -2, 0), **bow(20, 10)),
     "easeInOutCubic"),
    (1.1, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, BARRAGE]}]
