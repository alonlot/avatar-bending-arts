"""Fireball Barrage (ability 3) and its scatter variant. Fire spec: "Rapid alternating jabs while
stepping forward, shoulders snapping." No image reference (pose doc 5.2 rows 3, 4).

Northern Shaolin read: the windup bounces into a low left-lead bow stance and chambers both fists
at the ribs, hips wound back. The release throws five alternating straight jabs (R L R L R), each
reaching full extension ARM_LAG = 2 ticks after its dart leaves the hand (FireballBarrageCurve.jabTick:
one every 3 ticks); every jab snaps out with easeOutExpo, the other fist snaps back to the ribs on
the same beat, the torso yaw whips +-26 into each jab (the shoulders snapping), and the stance
switches lead twice (jab 2 and jab 4) so it reads as stepping forward. Then a long recovery.
The scatter release is three two-handed flings 4 ticks apart, both arms swept OUT (arm yaw: + =
toward the player's right, so the left arm's yaw is the negative of the right's), wider each time.

strikeSeconds is 0 for both (FireballBarrage.register): jab 0 is thrown in the cast tick.
"""
from rig import Clip, Pose, NEUTRAL

TICK = 0.05
LAG = 2
EXT = -92            # a jab at full extension (the clip test counts pitch <= -70 as extended)
RIB = (22, 0, 6)     # a fist chambered at the ribs (right; mirror the roll for the left)


def ease(arms, lower, head):
    return {"*": arms, "right_leg": lower, "left_leg": lower, "body": lower, "head": head}


def bow(lead, depth=26, width=6):
    """lead = 'left' or 'right': the forward leg; the other leg back."""
    if lead == "left":
        return dict(rl=(depth, 0, width), ll=(-depth, 0, -width))
    return dict(rl=(-depth, 0, width), ll=(depth, 0, -width))


def rib(side):
    return RIB if side == "right" else (RIB[0], 0, -RIB[2])


GATHER = Pose(ra=(-35, 0, -10), la=(-35, 0, 10), torso=(2, 4, 0), head=(8, 0, 0), **bow("left", 12, 4))
HOLD = Pose(ra=rib("right"), la=rib("left"), torso=(6, 12, 0), head=(6, 0, 0), **bow("left"))

WINDUP = Clip("fireball_barrage_windup", 0.6, [
    (0.0, NEUTRAL, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # a bounce: the hands rise to guard, the lead foot slides out, the chin drops
    (0.25, GATHER, ease("easeOutExpo", "easeOutCubic", "easeOutCubic")),
    # both fists rip back to the ribs, the hips wind back, the stance sinks
    (0.45, HOLD.but(ra=(28, 0, 6), la=(28, 0, -6), torso=(6, 15, 0), head=(4, 0, 0), **bow("left", 28)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.6, HOLD, None),
])


def jab_pose(j):
    """Jab j at full extension: right hand on even jabs. Lead leg: left, left, right, right, left."""
    right = j % 2 == 0
    lead = "right" if j in (2, 3) else "left"
    ext = (EXT, 0, 0)
    return Pose(ra=ext if right else rib("right"), la=rib("left") if right else ext,
                torso=(9, -26 if right else 26, 0), head=(8, 3 if right else -3, 0), **bow(lead, 28))


JAB_KEYS = [((3 * j + LAG) * TICK, jab_pose(j), ease("easeOutExpo", "easeOutCubic", "easeOutCubic"))
            for j in range(5)]

RELEASE = Clip("fireball_barrage_release", 1.2, [
    (0.0, HOLD, ease("easeOutExpo", "easeOutCubic", "easeOutCubic")),
    *JAB_KEYS,
    # follow-through: the last fist snaps back, the stance holds, then a long settle
    (0.85, Pose(ra=(26, 0, 6), la=rib("left"), torso=(5, 6, 0), head=(4, 0, 0), **bow("left", 26)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.2, NEUTRAL, None),
])


def fling(i):
    """Fling i: both arms swept forward and out, wider each throw; a step deeper each time."""
    yaw = (28, 36, 46)[i]
    return Pose(ra=(-84, yaw, 0), la=(-84, -yaw, 0), torso=(10, (-8, 8, -8)[i], 0),
                head=(7 + i, 0, 0), **bow("left", 24 + 4 * i))


def gather(i):
    """Between flings: the hands pull back crossed in front of the ribs to load the next throw."""
    return Pose(ra=(10, -10, -8), la=(10, 10, 8), torso=(4, (6, -6)[i], 0), head=(4, 0, 0), **bow("left", 26 + 4 * i))


SNAP = ease("easeOutExpo", "easeOutCubic", "easeOutCubic")
SCATTER = Clip("fireball_barrage_scatter_release", 1.1, [
    (0.0, HOLD, SNAP),
    (0.1, fling(0), ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.2, gather(0), SNAP),
    (0.3, fling(1), ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.4, gather(1), SNAP),
    (0.5, fling(2), ease("easeOutBack", "easeInOutSine", "easeInOutSine")),
    (0.75, Pose(ra=(-40, 20, 0), la=(-40, -20, 0), torso=(5, -4, 0), head=(4, 0, 0), **bow("left", 20)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.1, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, SCATTER], "signature": False}]
