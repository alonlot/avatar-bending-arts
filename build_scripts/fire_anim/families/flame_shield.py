"""Flame Shield (ability 8). Spec row: crossed forearms, then a circular parry outward (Jeong Jeong);
FA-5 (deep wide horse stance, both arms raised overhead) for the placed wall. Northern Shaolin
read: the windup steps out into a wide horse stance while the arms circle down-out and sweep in
to cross in front of the face (crossed with YAW: roll at a near-horizontal pitch would splay the
forearms apart); the hold breathes behind the cross. The deflection release snaps the forearms
outward (the parry) and circles them up overhead; the wall throws the crossed arms straight up
with a stomp deeper into the horse stance and drives them forward; the sphere draws one big
circle: down low, level out to the sides, up overhead, the torso turning with it."""
from rig import Clip, Pose, NEUTRAL


def horse(r):
    return {"rl": (0, 0, r), "ll": (0, 0, -r)}


CROSSED = Pose(ra=(-102, -36, 0), la=(-102, 36, 0), torso=(6, 6, 0), head=(10, 0, 0), **horse(30))

WINDUP = Clip("flame_shield_windup", 0.8, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # step out wide, the arms circle down and out, chest open, chin up
    (0.3, Pose(ra=(-28, 0, 42), la=(-28, 0, -42), torso=(-3, -14, 0), head=(-4, -8, 0), **horse(18)),
     {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # sink into the horse stance as the forearms sweep in and cross high
    (0.6, CROSSED.but(ra=(-114, -42, 0), la=(-114, 42, 0), torso=(8, 10, 0), head=(12, 3, 0), **horse(33)),
     "easeInOutSine"),
    (0.8, CROSSED, None),
])

LOOP = Clip("flame_shield_charge_loop", 1.0, [
    (0.0, CROSSED, "easeInOutSine"),
    (0.5, CROSSED.but(ra=(-106, -39, 0), la=(-106, 39, 0), torso=(8, -5, 0), head=(12, 4, 0), **horse(32)),
     "easeInOutSine"),
    (1.0, CROSSED, None),
], loop=True)

PARRY = Pose(ra=(-94, 56, 0), la=(-94, -56, 0), torso=(4, -14, 0), head=(4, -4, 0), **horse(33))
OVERHEAD = Pose(ra=(-165, 0, 22), la=(-165, 0, -22), torso=(-4, 6, 0), head=(-8, 0, 0), **horse(32))

RELEASE = Clip("flame_shield_release", 1.0, [
    (0.0, CROSSED, {"*": "easeOutExpo"}),
    # the circular parry outward...
    (0.1, PARRY, {"*": "easeInOutSine", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # ...carried round and up overhead (FA-5)
    (0.3, OVERHEAD, "easeInOutSine"),
    (0.55, OVERHEAD.but(ra=(-168, 0, 18), la=(-168, 0, -18), torso=(-3, -4, 0), head=(-6, 2, 0), **horse(30)),
     "easeInOutCubic"),
    (1.0, NEUTRAL, None),
])

UP = Pose(ra=(-172, -14, 0), la=(-172, 14, 0), torso=(-6, 0, 0), head=(-10, 0, 0), **horse(37))
DRIVE = Pose(ra=(-118, 0, 14), la=(-118, 0, -14), torso=(10, -6, 0), head=(6, -2, 0), **horse(37))

WALL = Clip("flame_shield_wall_release", 1.1, [
    # the crossed arms thrown straight up with a stomp into a deeper horse stance
    (0.0, CROSSED, {"*": "easeOutExpo"}),
    (0.15, UP, {"*": "easeInOutSine"}),
    # and driven forward: the wall erupts ahead
    (0.3, DRIVE, {"*": "easeOutCirc", "right_arm": "easeOutElastic", "left_arm": "easeOutElastic"}),
    (0.7, DRIVE.but(ra=(-112, 0, 18), la=(-112, 0, -18), torso=(8, 4, 0), head=(4, 2, 0), **horse(34)),
     "easeInOutCubic"),
    (1.1, NEUTRAL, None),
])

SPHERE = Clip("flame_shield_sphere_release", 1.5, [
    (0.0, CROSSED, "easeInOutSine"),
    # down low and behind, crouched, the torso turning one way
    (0.2, Pose(ra=(22, 0, 20), la=(22, 0, -20), torso=(12, -20, 0), head=(12, -6, 0), **horse(35)),
     {"*": "easeOutCirc"}),
    # level out to the sides
    (0.45, Pose(ra=(0, 0, 90), la=(0, 0, -90), torso=(2, 10, 0), head=(0, 6, 0), **horse(33)), "easeInOutSine"),
    # up overhead, the torso turning the other way: the circle closes
    (0.7, Pose(ra=(-170, 0, 15), la=(-170, 0, -15), torso=(-6, 22, 0), head=(-10, 4, 0), **horse(30)),
     "easeInOutSine"),
    (0.95, Pose(ra=(-172, 0, 10), la=(-172, 0, -10), torso=(-4, -8, 0), head=(-6, -4, 0), **horse(31)),
     "easeInOutCubic"),
    (1.5, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, WALL, SPHERE]}]
