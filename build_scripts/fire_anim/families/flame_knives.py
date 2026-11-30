"""Flame Knives (ability 4). Spec row: knife-hand guard, elbows close, short slashing arcs (Korra
cutting Tenzin's chains). Northern Shaolin read: the windup coils (hands drawn in to the chest,
torso wound, sink) and opens into a left-lead bow stance with the right knife hand cocked OUT to
the right and the left hand guarding in front. The slash snaps across the body in 2 ticks
(STRIKE_SECONDS = 0.1) while the rear hand chambers back to the hip, then follows through and
recovers. The blowtorch drives the arm straight down the beam and holds it while the beam hisses;
the heat touch is a low lunge, palm pressed forward and down."""
from rig import Clip, Pose, NEUTRAL


def bow(p, r):
    """Left-lead bow stance: lead (left) leg forward, rear (right) leg back, both rolled out by r.
    Equal sole lift on both legs, so both feet stay on the ground."""
    return {"ll": (-p, 0, -r), "rl": (p, 0, r)}


# The guard every release starts from: knife hand wound out to the right, other hand in front.
GUARD = Pose(ra=(-70, 40, 0), la=(-82, 18, 0), torso=(6, 18, 0), head=(6, -6, 0), **bow(22, 12))

WINDUP = Clip("flame_knives_windup", 0.6, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # coil: both hands drawn in close to the chest (elbows close), torso wound, the stance sinks
    (0.25, Pose(ra=(-45, 10, 0), la=(-50, -6, 0), torso=(4, 26, 0), head=(9, -10, 0), **bow(14, 8)),
     {"*": "easeOutBack", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    # the guard opens, the knife hand cocks a little past its mark
    (0.45, GUARD.but(ra=(-73, 46, 0), la=(-86, 22, 0), torso=(6, 21, 0), head=(7, -8, 0)), "easeInOutSine"),
    (0.6, GUARD, None),
])

# The slash: across the body in 2 ticks, rear hand chambered to the hip, stance deeper.
SLASH = Pose(ra=(-86, -42, 0), la=(28, 0, -10), torso=(8, -22, 0), head=(10, -10, 0), **bow(34, 14))

RELEASE = Clip("flame_knives_release", 0.7, [
    (0.0, GUARD, {"*": "easeOutExpo"}),
    (0.1, SLASH, {"*": "easeOutCirc", "right_arm": "easeOutBack"}),
    # follow-through: the hand carries on across, the torso keeps turning
    (0.2, SLASH.but(ra=(-76, -60, 0), la=(32, 0, -14), torso=(10, -28, 0), head=(9, -14, 0)), "easeInOutSine"),
    (0.4, SLASH.but(ra=(-58, -34, 0), la=(12, 0, -8), torso=(6, -14, 0), head=(5, -6, 0), **bow(20, 10)),
     "easeInOutCubic"),
    (0.7, NEUTRAL, None),
])

# Blowtorch: the arm straight down the beam, rear hand back, shoulder driven in, held while it hisses.
THRUST = Pose(ra=(-90, 0, 0), la=(30, 0, -14), torso=(6, -20, 0), head=(6, -2, 0), **bow(30, 14))

BLOWTORCH = Clip("flame_knives_blowtorch_release", 0.9, [
    (0.0, GUARD, {"*": "easeOutExpo"}),
    (0.1, THRUST, "easeInOutSine"),
    # the beam pushes back: a small tremor in the held arm, the stance braces deeper
    (0.3, THRUST.but(ra=(-93, 2, 0), torso=(7, -22, 0), head=(8, 0, 0), **bow(32, 15)), "easeInOutSine"),
    (0.5, THRUST.but(ra=(-89, -1, 0), head=(7, -3, 0)), "easeInOutCubic"),
    (0.9, NEUTRAL, None),
])

# Heat touch: a low lunge, palm pressed forward and down onto the object, eyes on it.
TOUCH = Pose(ra=(-52, -6, 0), la=(-68, 16, 0), torso=(18, -12, 0), head=(16, -4, 0), **bow(30, 8))

HEAT_TOUCH = Clip("flame_knives_heat_touch_release", 0.85, [
    (0.0, GUARD, {"*": "easeOutCirc"}),
    (0.15, TOUCH, "easeInOutSine"),
    # pressing the heat in: lean a little further, chin down
    (0.35, TOUCH.but(ra=(-48, -6, 0), torso=(21, -14, 0), head=(18, -6, 0)), "easeInOutSine"),
    (0.5, TOUCH, "easeInOutCubic"),
    (0.85, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, BLOWTORCH, HEAT_TOUCH]}]
