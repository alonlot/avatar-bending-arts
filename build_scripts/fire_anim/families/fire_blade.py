"""Fire Blade (ability 7). Spec row: crescent arm slash with a tight, sharp stop (the "condensing"
beat); FA-2 (Zuko: deep lunge, rear fist raised at the head, lead arm swung low and across in a
crescent from low to high). Northern Shaolin read: the windup gathers (arms crossed low, sink),
then opens into the deep lunge with the blade arm flung back low and the rear fist up at the head.
The release accelerates the arm through low-forward (tick 2) into the raised, across-the-body end
of the crescent at tick 3 (STRIKE_SECONDS = 0.15) and STOPS dead: the arm holds to 0.3 s while the
stance condenses (sinks deeper, chin tucks), then the arm lets go into its follow-through. The
disc is a spinning sidearm throw, arm level at tick 2 (DISC_THROW_BEAT_SECONDS = 0.1)."""
from rig import Clip, Pose, NEUTRAL


def bow(p, r):
    """Left-lead bow stance with equal sole lift on both legs."""
    return {"ll": (-p, 0, -r), "rl": (p, 0, r)}


# FA-2 hold: blade arm back and low, rear fist up at the head, torso wound, deep lunge.
DRAWN = Pose(ra=(45, 26, 14), la=(-150, 0, -26), torso=(4, 34, 0), head=(2, 8, 0), **bow(34, 10))

WINDUP = Clip("fire_blade_windup", 0.8, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # gather: both arms cross low in front, the stance narrows and sinks, chin down
    (0.3, Pose(ra=(-32, -30, 0), la=(-40, 26, 0), torso=(8, -10, 0), head=(10, -6, 0), **bow(12, 6)),
     {"*": "easeOutBack", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    # open into the lunge: the blade arm swings back past its mark, the rear fist rises
    (0.6, DRAWN.but(ra=(52, 30, 16), la=(-156, 0, -30), torso=(2, 38, 0), head=(0, 10, 0), **bow(36, 11)),
     "easeInOutSine"),
    (0.8, DRAWN, None),
])

LOW = Pose(ra=(-35, 14, 0), la=(-144, 0, -28), torso=(6, 6, 0), head=(6, 2, 0), **bow(40, 12))
STOP_ARM = (-128, -48, 0)
STOP = Pose(ra=STOP_ARM, la=(-140, 0, -30), torso=(8, -30, 0), head=(10, -12, 0), **bow(40, 13))
CONDENSED = STOP.but(torso=(11, -33, 0), head=(13, -14, 0), **bow(44, 15))

RELEASE = Clip("fire_blade_release", 0.8, [
    # explosive: the arm accelerates (ease-in) through the low pass and hits the stop at full speed
    (0.0, DRAWN, {"*": "easeInQuad", "torso": "easeOutExpo", "head": "easeOutExpo"}),
    (0.1, LOW, "linear"),
    (0.15, STOP, {"*": "easeOutCirc"}),
    # the condensing beat: the arm is frozen, the body sinks into it
    (0.3, CONDENSED, {"*": "easeOutCubic", "right_arm": "easeOutBack"}),
    (0.5, CONDENSED.but(ra=(-108, -62, 0), la=(-90, 10, -20), torso=(8, -36, 0), head=(8, -10, 0), **bow(32, 12)),
     "easeInOutCubic"),
    (0.8, NEUTRAL, None),
])

THROW = Pose(ra=(-90, -20, 0), la=(22, 0, -30), torso=(6, -34, 0), head=(6, -10, 0), **bow(36, 14))

DISC = Clip("fire_blade_disc_release", 0.9, [
    (0.0, DRAWN, {"*": "easeOutExpo"}),
    (0.1, THROW, {"*": "easeOutCirc", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # the whole body spins on through the throw
    (0.3, THROW.but(ra=(-74, -66, 0), la=(30, 0, -36), torso=(10, -46, 0), head=(8, -16, 0), **bow(38, 15)),
     "easeInOutSine"),
    (0.55, THROW.but(ra=(-46, -40, 0), la=(14, 0, -16), torso=(6, -22, 0), head=(5, -8, 0), **bow(22, 10)),
     "easeInOutCubic"),
    (0.9, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, DISC]}]
