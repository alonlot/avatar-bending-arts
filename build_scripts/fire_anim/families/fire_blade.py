"""Fire Blade (ability 7). Spec row: crescent arm slash with a tight, sharp stop (the "condensing"
beat); FA-2 (Zuko: deep lunge, rear fist raised at the head, lead arm swung low and across in a
crescent from low to high). Northern Shaolin read: the windup gathers (arms crossed low, sink),
then opens into the deep lunge with the blade arm flung back low and the rear fist up at the head.
The release accelerates the arm through low-forward (tick 2) into the raised, across-the-body end
of the crescent at tick 3 (STRIKE_SECONDS = 0.15) and STOPS dead: the arm holds to 0.3 s while the
stance condenses (sinks deeper, chin tucks), then the arm lets go into its follow-through. The
disc is a sidearm throw: a 0.25 s coil, arm level at 0.35 s (DISC_THROW_BEAT_SECONDS).

Amplitudes follow the in-game recording ruling (poses read MILD in game): bow stances with leg
pitch (lead about -40, rear about +35) plus roll, torso yaw 35-50 and pitch 10-20 on strikes,
head offsets 15-25 degrees on the key beats, full arm extension and chamber."""
from rig import Clip, Pose, NEUTRAL


def bow(lead, rear, r):
    """Left-lead bow stance; the foot with the larger lift floats by under 1 px."""
    return {"ll": (-lead, 0, -r), "rl": (rear, 0, r)}


# FA-2 hold: blade arm flung back and low, rear fist up at the head, torso wound, deep lunge.
DRAWN = Pose(ra=(62, 30, 16), la=(-150, 0, -28), torso=(6, 45, 0), head=(4, 20, 0), **bow(38, 34, 13))

WINDUP = Clip("fire_blade_windup", 0.8, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # gather: both arms cross low in front, the stance narrows and sinks, chin down
    (0.3, Pose(ra=(-34, -36, 0), la=(-42, 30, 0), torso=(12, -16, 0), head=(20, -12, 0), **bow(16, 14, 7)),
     {"*": "easeOutBack", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    # open into the lunge: the blade arm swings back past its mark, the rear fist rises
    (0.6, DRAWN.but(ra=(70, 34, 18), la=(-158, 0, -32), torso=(4, 50, 0), head=(2, 24, 0), **bow(40, 35, 14)),
     "easeInOutSine"),
    (0.8, DRAWN, None),
])

LOW = Pose(ra=(-35, 16, 0), la=(-144, 0, -30), torso=(10, 8, 0), head=(14, 4, 0), **bow(40, 35, 15))
STOP_ARM = (-142, -62, 0)
STOP = Pose(ra=STOP_ARM, la=(-140, 0, -32), torso=(14, -42, 0), head=(18, -20, 0), **bow(40, 35, 15))
CONDENSED = STOP.but(torso=(18, -46, 0), head=(24, -22, 0), **bow(44, 38, 17))

RELEASE = Clip("fire_blade_release", 0.8, [
    # explosive: the arm accelerates (ease-in) through the low pass and hits the stop at full speed
    (0.0, DRAWN, {"*": "easeInQuad", "torso": "easeOutExpo", "head": "easeOutExpo"}),
    (0.1, LOW, "linear"),
    (0.15, STOP, {"*": "easeOutCirc"}),
    # the condensing beat: the arm is frozen, the body sinks into it
    (0.3, CONDENSED, {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # let go: the arm swings on, the head snaps back up
    (0.5, CONDENSED.but(ra=(-112, -78, 0), la=(-90, 12, -20), torso=(10, -50, 0), head=(-6, -14, 0), **bow(32, 29, 12)),
     "easeInOutCubic"),
    (0.8, NEUTRAL, None),
])

THROW = Pose(ra=(-90, -24, 0), la=(40, 0, -34), torso=(12, -44, 0), head=(16, -18, 0), **bow(40, 35, 15))
# The coil before the throw: the arm cocks further back, the body winds and sinks (0.25 s of anticipation).
COIL = DRAWN.but(ra=(78, 40, 20), la=(-160, 0, -34), torso=(8, 60, 0), head=(6, 30, 0), **bow(44, 38, 17))

# DISC_STRIKE_SECONDS = 0.35: the server spawns the disc on the throw keyframe.
DISC = Clip("fire_blade_disc_release", 1.25, [
    (0.0, DRAWN, {"*": "easeInOutSine"}),
    (0.25, COIL, {"*": "easeOutCubic"}),
    (0.35, THROW, {"*": "easeOutCirc", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # the whole body spins on through the throw
    (0.65, THROW.but(ra=(-74, -80, 0), la=(46, 0, -40), torso=(16, -56, 0), head=(18, -24, 0), **bow(42, 37, 16)),
     "easeInOutSine"),
    (0.9, THROW.but(ra=(-46, -44, 0), la=(16, 0, -16), torso=(8, -26, 0), head=(-4, -10, 0), **bow(24, 22, 10)),
     "easeInOutCubic"),
    (1.25, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, DISC]}]
