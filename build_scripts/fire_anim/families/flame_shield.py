"""Flame Shield (ability 8). Spec row: crossed forearms, then a circular parry outward (Jeong Jeong);
FA-5 (deep wide horse stance, both arms raised overhead) for the placed wall. Northern Shaolin
read: the windup steps out into a wide horse stance while the arms circle down-out and sweep in
to cross in front of the face (crossed with YAW: roll at a near-horizontal pitch would splay the
forearms apart); the hold breathes behind the cross. The deflection release snaps the forearms
outward (the parry) and circles them up overhead; the wall throws the crossed arms straight up
with a stomp deeper into the horse stance and drives them forward; the sphere draws one big
circle: down low, level out to the sides, up overhead, the torso turning with it.

Amplitudes follow the in-game recording ruling (poses read MILD in game): horse stance roll
30-35 and more on the stomp, torso yaw 35-50 and pitch 10-20 on the strikes, head offsets 15-25
degrees on the key beats, full arm extension, overshoot eases on the arms."""
from rig import Clip, Pose, NEUTRAL


def horse(r):
    return {"rl": (0, 0, r), "ll": (0, 0, -r)}


CROSSED = Pose(ra=(-102, -38, 0), la=(-102, 38, 0), torso=(10, 8, 0), head=(18, 0, 0), **horse(33))

WINDUP = Clip("flame_shield_windup", 0.8, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # step out wide, the arms circle down and out, chest open, chin up
    (0.3, Pose(ra=(-28, 0, 50), la=(-28, 0, -50), torso=(-6, -22, 0), head=(-15, -12, 0), **horse(20)),
     {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # sink into the horse stance as the forearms sweep in and cross high
    (0.6, CROSSED.but(ra=(-116, -46, 0), la=(-116, 46, 0), torso=(12, 14, 0), head=(20, 4, 0), **horse(35)),
     {"*": "easeInOutSine", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.8, CROSSED, None),
])

LOOP = Clip("flame_shield_charge_loop", 1.0, [
    (0.0, CROSSED, "easeInOutSine"),
    (0.5, CROSSED.but(ra=(-106, -41, 0), la=(-106, 41, 0), torso=(13, -8, 0), head=(20, 8, 0), **horse(35)),
     "easeInOutSine"),
    (1.0, CROSSED, None),
], loop=True)

PARRY = Pose(ra=(-94, 65, 0), la=(-94, -65, 0), torso=(12, -36, 0), head=(16, -16, 0), **horse(35))
OVERHEAD = Pose(ra=(-168, 0, 24), la=(-168, 0, -24), torso=(-6, 10, 0), head=(-20, 0, 0), **horse(34))

# The held guard: forearms crossed in front of the chest, palms out toward the threat, the disc
# burning in front of the hands (the rig is rigid: two straight arms crossing at chest height).
GUARD = Pose(ra=(-88, -22, 0), la=(-88, 22, 0), torso=(4, 0, 0), head=(4, 0, 0), **horse(30))
GUARD_BREATH = GUARD.but(ra=(-92, -26, 0), la=(-92, 26, 0), torso=(6, 3, 0), head=(6, 0, 0), **horse(31))
GUARD_KEYS = [(0.9, GUARD, "easeInOutSine")]
for _i in range(1, 11):
    GUARD_KEYS.append((0.9 + _i * 0.5, GUARD_BREATH if _i % 2 else GUARD, "easeInOutSine"))
GUARD_KEYS.append((5.8, GUARD, "easeInOutSine"))
GUARD_KEYS = [k for k in GUARD_KEYS if k[0] < 5.8] + [GUARD_KEYS[-1]]

RELEASE = Clip("flame_shield_release", 6.0, [
    (0.0, CROSSED, {"*": "easeOutExpo", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # the circular parry outward...
    (0.1, PARRY, {"*": "easeInOutSine", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # ...carried round and up overhead (FA-5)
    (0.3, OVERHEAD, "easeInOutSine"),
    (0.55, OVERHEAD.but(ra=(-170, 0, 20), la=(-170, 0, -20), torso=(-4, -6, 0), head=(-16, 4, 0), **horse(32)),
     "easeInOutCubic"),
    # the guard: the circle comes down into the shield pose and HOLDS while the disc burns
    # (a fully held shield lives 6 s, so the clip is 6 s and only lets go at the very end)
] + GUARD_KEYS + [
    (6.0, NEUTRAL, None),
])

UP = Pose(ra=(-174, -14, 0), la=(-174, 14, 0), torso=(-8, 0, 0), head=(-22, 0, 0), **horse(40))
DRIVE = Pose(ra=(-118, 0, 14), la=(-118, 0, -14), torso=(16, -12, 0), head=(16, -4, 0), **horse(40))

WALL = Clip("flame_shield_wall_release", 1.1, [
    # the crossed arms thrown straight up with a stomp into a deeper horse stance
    (0.0, CROSSED, {"*": "easeOutExpo", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.15, UP, {"*": "easeInOutSine"}),
    # and driven forward: the wall erupts ahead
    (0.3, DRIVE, {"*": "easeOutCirc", "right_arm": "easeOutElastic", "left_arm": "easeOutElastic"}),
    (0.7, DRIVE.but(ra=(-112, 0, 18), la=(-112, 0, -18), torso=(12, 8, 0), head=(8, 4, 0), **horse(36)),
     "easeInOutCubic"),
    (1.1, NEUTRAL, None),
])

SPHERE = Clip("flame_shield_sphere_release", 1.5, [
    (0.0, CROSSED, "easeInOutSine"),
    # down low and behind, crouched, the torso turning one way
    (0.2, Pose(ra=(28, 0, 22), la=(28, 0, -22), torso=(18, -38, 0), head=(22, -16, 0), **horse(37)),
     {"*": "easeOutCirc", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # level out to the sides
    (0.45, Pose(ra=(0, 0, 90), la=(0, 0, -90), torso=(4, 10, 0), head=(0, 12, 0), **horse(35)), "easeInOutSine"),
    # up overhead, the torso turning the other way: the circle closes
    (0.7, Pose(ra=(-172, 0, 15), la=(-172, 0, -15), torso=(-8, 40, 0), head=(-20, 10, 0), **horse(33)),
     "easeInOutSine"),
    (0.95, Pose(ra=(-174, 0, 10), la=(-174, 0, -10), torso=(-6, -12, 0), head=(-12, -8, 0), **horse(33)),
     "easeInOutCubic"),
    (1.5, NEUTRAL, None),
])

# Parry-and-return (Iroh redirecting a fireball, show p6 7:21): the open right palm meets the incoming
# fire (0.1 s), the arm sweeps it round the body in a wide arc with the torso turning after the hand
# (0.1-0.45 s), then the punch throws it back along the look (0.5 s: FireRedirectMath.SWING_TICKS after
# the catch, the tick the blast leaves). Played by FireRedirect through the pseudo id flame_shield_parry.
CATCH_P = Pose(ra=(-92, -12, 8), la=(-24, 0, -22), torso=(6, 14, 0), head=(8, 14, 0), **horse(30))
SWEEP_A = Pose(ra=(-84, 62, 6), la=(-34, 0, -26), torso=(10, -34, 0), head=(10, -26, 0), **horse(33))
SWEEP_B = Pose(ra=(-56, 96, 10), la=(-40, 0, -30), torso=(14, -58, 0), head=(12, -40, 0), **horse(35))
THROW = Pose(ra=(-94, -4, 0), la=(26, 0, -24), torso=(16, 30, 0), head=(6, 6, 0), **horse(36))

PARRY_CLIP = Clip("flame_shield_parry", 1.2, [
    (0.0, GUARD, {"*": "easeOutCubic", "right_arm": "easeOutBack"}),
    (0.1, CATCH_P, {"*": "easeInOutSine"}),
    (0.25, SWEEP_A, {"*": "easeInOutSine"}),
    (0.4, SWEEP_B, {"*": "easeInQuint", "torso": "easeInOutSine", "head": "easeInOutSine"}),
    (0.5, THROW, {"*": "easeOutCubic", "right_arm": "easeOutBack"}),
    (0.75, THROW.but(ra=(-90, 0, 0), torso=(12, 22, 0)), "easeInOutSine"),
    (1.2, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, WALL, SPHERE], "followups": [PARRY_CLIP]}]
