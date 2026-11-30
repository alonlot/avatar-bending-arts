"""Flame Knives (ability 4). Spec row: knife-hand guard, elbows close, short slashing arcs (Korra
cutting Tenzin's chains). Northern Shaolin read: the windup coils (hands drawn in to the chest,
torso wound, sink) and opens into a left-lead bow stance with the right knife hand cocked OUT to
the right and the left hand guarding in front. The slash snaps across the body in 2 ticks
(STRIKE_SECONDS = 0.1) while the rear hand chambers back to the hip, then follows through and
recovers. The blowtorch drives the arm straight down the beam and holds it while the beam hisses;
the heat touch is a low lunge, palm pressed forward and down.

Amplitudes follow the in-game recording ruling (poses read MILD in game): bow stances use leg
pitch (lead about -40, rear about +35) plus roll, torso yaw 35-50 and pitch 10-20 on strikes,
head offsets 15-25 degrees on the key beats, full arm extension and chamber."""
from rig import Clip, Pose, NEUTRAL


def bow(lead, rear, r):
    """Left-lead bow stance: lead (left) leg pitched forward, rear (right) leg back, both rolled
    out by r. The body drops by the smaller sole lift (the generator), the other foot floats
    by the difference (under 1 px for these values)."""
    return {"ll": (-lead, 0, -r), "rl": (rear, 0, r)}


# The guard every release starts from: knife hand wound out to the right, other hand in front.
GUARD = Pose(ra=(-66, 52, 0), la=(-84, 20, 0), torso=(8, 28, 0), head=(15, -14, 0), **bow(30, 27, 12))

WINDUP = Clip("flame_knives_windup", 0.6, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # coil: both hands drawn in close to the chest (elbows close), torso wound, the stance sinks
    (0.25, Pose(ra=(-42, 8, 0), la=(-48, -8, 0), torso=(6, 36, 0), head=(18, -20, 0), **bow(18, 16, 9)),
     {"*": "easeOutBack", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    # the guard opens, the knife hand cocks a little past its mark
    (0.45, GUARD.but(ra=(-70, 58, 0), la=(-88, 24, 0), torso=(8, 32, 0), head=(16, -16, 0)), "easeInOutSine"),
    (0.6, GUARD, None),
])

# The slash: across the body in 2 ticks, rear hand chambered to the hip, deep bow stance.
SLASH = Pose(ra=(-90, -55, 0), la=(45, 0, -12), torso=(14, -38, 0), head=(20, -20, 0), **bow(40, 35, 15))

RELEASE = Clip("flame_knives_release", 0.7, [
    (0.0, GUARD, {"*": "easeOutExpo", "left_arm": "easeOutBack"}),
    (0.1, SLASH, {"*": "easeOutCirc", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # follow-through: the hand carries on across, the torso keeps turning
    (0.2, SLASH.but(ra=(-80, -72, 0), la=(50, 0, -16), torso=(16, -46, 0), head=(18, -24, 0)), "easeInOutSine"),
    (0.4, SLASH.but(ra=(-58, -40, 0), la=(18, 0, -8), torso=(8, -20, 0), head=(6, -10, 0), **bow(24, 22, 10)),
     "easeInOutCubic"),
    (0.7, NEUTRAL, None),
])

# Blowtorch: the arm straight down the beam, rear hand chambered, shoulder driven in, held while it hisses.
THRUST = Pose(ra=(-90, 0, 0), la=(45, 0, -14), torso=(12, -36, 0), head=(16, 0, 0), **bow(40, 35, 15))

BLOWTORCH = Clip("flame_knives_blowtorch_release", 0.9, [
    (0.0, GUARD, {"*": "easeOutExpo", "left_arm": "easeOutBack"}),
    (0.1, THRUST, "easeInOutSine"),
    # the beam pushes back: the head snaps back, a tremor in the held arm, the stance braces deeper
    (0.3, THRUST.but(ra=(-93, 2, 0), torso=(10, -38, 0), head=(-8, 4, 0), **bow(42, 37, 16)), "easeInOutSine"),
    (0.5, THRUST.but(ra=(-89, -1, 0), head=(12, -3, 0)), "easeInOutCubic"),
    (0.9, NEUTRAL, None),
])

# Heat touch: a low lunge, palm pressed forward and down onto the object, eyes on it.
TOUCH = Pose(ra=(-50, -8, 0), la=(-72, 18, 0), torso=(20, -32, 0), head=(24, -8, 0), **bow(40, 35, 12))

HEAT_TOUCH = Clip("flame_knives_heat_touch_release", 0.85, [
    (0.0, GUARD, {"*": "easeOutCirc", "right_arm": "easeOutBack"}),
    (0.15, TOUCH, "easeInOutSine"),
    # pressing the heat in: lean a little further, chin down
    (0.35, TOUCH.but(ra=(-46, -8, 0), torso=(23, -34, 0), head=(26, -10, 0)), "easeInOutSine"),
    (0.5, TOUCH, "easeInOutCubic"),
    (0.85, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, BLOWTORCH, HEAT_TOUCH]}]
