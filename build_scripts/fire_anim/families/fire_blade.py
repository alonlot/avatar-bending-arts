"""Fire Blade (ability 7). Spec row: crescent arm slash with a tight, sharp stop (the "condensing"
beat); FA-2 (Zuko: deep lunge, rear fist raised at the head, lead arm swung low and across in a
crescent from low to high). Northern Shaolin read: the windup gathers (arms crossed low, sink),
then opens into the deep lunge with the blade arm flung back low and the rear fist up at the head.
The release is a two-arm swing in a horse stance: both arms gather to the right (0.15 s), sweep level
across the front (0.25 s) and STOP dead at 0.35 s (STRIKE_SECONDS) while the stance condenses (sinks
deeper, chin tucks, to 0.45 s), then the arms let go into their follow-through. The server throws
the travelling crescent on that beat. The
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

def horse(pitch, roll):
    """Horse stance: both legs wide, knees slightly forward, the body sinks by the derived ground drop."""
    return {"ll": (-pitch, 0, -roll), "rl": (-pitch, 0, roll)}


# The two-arm swing (STRIKE_SECONDS = 0.35): both arms gather to the right at shoulder height in a
# horse stance, then sweep level across the front to the left, the crescent wrapping the waist.
COILED = Pose(ra=(-84, 96, 8), la=(-80, 58, -8), torso=(4, 58, 0), head=(4, 32, 0), **horse(14, 38))
SWEEPING = Pose(ra=(-72, 18, 0), la=(-68, -8, 0), torso=(12, 6, 0), head=(14, 2, 0), **horse(14, 38))
STOP = Pose(ra=(-94, -62, 0), la=(-96, -78, 0), torso=(14, -44, 0), head=(18, -20, 0), **horse(14, 38))
CONDENSED = STOP.but(torso=(18, -48, 0), head=(24, -22, 0), **horse(18, 42))

RELEASE = Clip("fire_blade_release", 0.9, [
    # explosive: the arms accelerate (ease-in) out of the lunge into the horse stance and the coil
    (0.0, DRAWN, {"*": "easeInQuad", "torso": "easeOutExpo", "head": "easeOutExpo"}),
    (0.15, COILED, {"*": "easeOutCubic"}),
    # the sweep passes low in front, then hits the stop at full speed (no ease-out cushion)
    (0.25, SWEEPING, "linear"),
    (0.35, STOP, {"*": "easeOutCirc"}),
    # the condensing beat: the arms are frozen, the body sinks into the horse stance
    (0.45, CONDENSED, {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    # let go: the arms swing on, the head snaps back up
    (0.6, CONDENSED.but(ra=(-104, -84, 0), la=(-100, -92, 0), torso=(10, -52, 0), head=(-6, -14, 0), **horse(12, 34)),
     "easeInOutCubic"),
    (0.9, NEUTRAL, None),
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
