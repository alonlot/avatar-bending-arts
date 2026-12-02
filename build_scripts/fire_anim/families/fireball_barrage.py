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

strikeSeconds: 0 for the primary (jab 0 is thrown in the cast tick); 0.3 for the scatter (cock-back first).
"""
from rig import Clip, Pose, NEUTRAL

TICK = 0.05
LAG = 2
EXT = -92            # a jab at full extension (the clip test counts pitch <= -70 as extended)
RIB = (32, 0, 8)     # a fist fully chambered at the ribs (right; mirror the roll for the left)


def ease(arms, lower, head, torso=None):
    e = {"*": arms, "right_leg": lower, "left_leg": lower, "body": lower, "head": head}
    if torso:
        e["torso"] = torso
    return e


def bow(lead, front=40, rear=35, width=15):
    """Sized for the game camera (in-game recording: renderer-sized stances read MILD).
    lead = 'left' or 'right': the forward leg (pitch -front); the other leg back (pitch +rear)."""
    if lead == "left":
        return dict(rl=(rear, 0, width), ll=(-front, 0, -width))
    return dict(rl=(-front, 0, width), ll=(rear, 0, -width))


def rib(side):
    return RIB if side == "right" else (RIB[0], 0, -RIB[2])


GATHER = Pose(ra=(-40, 0, -12), la=(-40, 0, 12), torso=(4, 6, 0), head=(20, 0, 0), **bow("left", 16, 14, 8))
HOLD = Pose(ra=rib("right"), la=rib("left"), torso=(8, 20, 0), head=(12, 0, 0), **bow("left"))

WINDUP = Clip("fireball_barrage_windup", 0.6, [
    (0.0, NEUTRAL, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # a bounce: the hands rise to guard, the lead foot slides out, the eyes drop to the hands
    (0.25, GATHER, ease("easeOutBack", "easeOutCubic", "easeOutExpo", "easeOutExpo")),
    # both fists rip back to the ribs (overshoot), the hips wind back, the eyes snap up
    (0.45, HOLD.but(ra=(38, 0, 8), la=(38, 0, -8), torso=(6, 24, 0), head=(-6, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.6, HOLD, None),
])


def jab_pose(j):
    """Jab j at full extension: right hand on even jabs. Lead leg: left, left, right, right, left."""
    right = j % 2 == 0
    lead = "right" if j in (2, 3) else "left"
    ext = (EXT, 0, 0)
    return Pose(ra=ext if right else rib("right"), la=rib("left") if right else ext,
                torso=(14, -40 if right else 40, 0), head=(18, 12 if right else -12, 0), **bow(lead))


# every jab snaps out (arms: easeOutBack, overshooting the reach and the chamber) and the torso whips
JAB = ease("easeOutBack", "easeOutCubic", "easeOutExpo", "easeOutExpo")
JAB_KEYS = [((3 * j + LAG) * TICK, jab_pose(j), JAB) for j in range(5)]

RELEASE = Clip("fireball_barrage_release", 1.2, [
    (0.0, HOLD, JAB),
    *JAB_KEYS,
    # follow-through: the last fist snaps back, the head snaps up, the stance holds, a long settle
    (0.85, Pose(ra=(34, 0, 8), la=rib("left"), torso=(6, 10, 0), head=(0, 0, 0), **bow("left")),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.2, NEUTRAL, None),
])


def fling(i):
    """Fling i: both arms swept forward and out, wider each throw; a step deeper each time."""
    yaw = (28, 36, 46)[i]
    return Pose(ra=(-84, yaw, 0), la=(-84, -yaw, 0), torso=(16, (-20, 20, -20)[i], 0),
                head=(16 + 2 * i, 0, 0), **bow("left", 34 + 3 * i, 30 + 3 * i))


def gather(i):
    """Between flings: the hands pull back crossed in front of the ribs to load the next throw."""
    return Pose(ra=(24, -12, -8), la=(24, 12, 8), torso=(4, (12, -12)[i], 0), head=(0, 0, 0),
                **bow("left", 36 + 3 * i, 32 + 3 * i))


SNAP = ease("easeOutBack", "easeOutCubic", "easeOutExpo", "easeOutExpo")
# The scatter opens with a 0.3 s cock-back (FireballBarrageCurve.SCATTER_STRIKE_TICKS = 6): both fists
# wind back and out past the ribs, the torso loads, and the server throws the first fan on the strike
# beat; every later key sits STRIKE seconds later than in the old clip.
STRIKE = 0.3
COCK = Pose(ra=(30, 34, 14), la=(30, -34, -14), torso=(10, 30, 0), head=(14, 0, 0), **bow("left", 42, 38, 16))
SCATTER = Clip("fireball_barrage_scatter_release", 1.4, [
    (0.0, HOLD, SNAP),
    (0.2, COCK, ease("easeInOutSine", "easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (STRIKE + 0.1, fling(0), SNAP),
    (STRIKE + 0.2, gather(0), SNAP),
    (STRIKE + 0.3, fling(1), SNAP),
    (STRIKE + 0.4, gather(1), SNAP),
    (STRIKE + 0.5, fling(2), ease("easeOutBack", "easeInOutSine", "easeInOutSine")),
    (STRIKE + 0.75, Pose(ra=(-40, 20, 0), la=(-40, -20, 0), torso=(6, -6, 0), head=(4, 0, 0), **bow("left", 24, 20, 10)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.4, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, SCATTER], "signature": False}]
