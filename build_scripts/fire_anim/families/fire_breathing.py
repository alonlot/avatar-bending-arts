"""Fire Breathing (ability 11): the signature full-body breath. Spec row 11: "deep inhale, chest
expanding, held beat, explosive exhale with the head driving forward. Zero arm motion" (canon: it
works when bound). Pose reference FA-17 (Iroh: face close-up, mouth wide, head driving forward).

Northern Shaolin read WITHOUT the arms: the inhale steps out into a wide horse stance and arches the
chest up and back (torso pitched back, chin up, head lifted and drawn back), the charge loop is a slow
breathing hold on that stance, and the exhale snaps in 2 ticks into a forward bow-stance lunge with
the torso driving forward and twisting, and the HEAD thrust forward and down (head pitch plus a head
position offset of several px). The arms never pose: they stay at rest and only follow the chest by
a few degrees.

Magnitudes are deliberately large: in-game recordings showed that poses which look fine in the box
renderer read as mild from the recorder's camera (horse roll 30-35, bow stance pitch -40/+35 with
roll 15, torso yaw 35-50 on the strike, head pitch 25+ and a 5-6 px head drive).

strikeSeconds is 0 for all three (FireBreathing.register): the breath entity is visible at once, so
the exhale's peak lands 2 ticks into each release and is HELD for as long as the breath lives
(cone FireBreathCurve.CONE_LIFE_TICKS = 10 ticks, wall WALL_LIFE_TICKS = 20), then recovers.
"""
from rig import Clip, Pose, NEUTRAL

# Arms: at rest, following the chest by a few degrees (the zero-arm-motion rule).
ARMS_IN = dict(ra=(-3, 0, 4), la=(-3, 0, -4))     # the ribs open: arms drift a hair out
ARMS_OUT = dict(ra=(4, 0, 2), la=(4, 0, -2))      # the chest drives forward: arms trail a hair

# The held inhale every clip of the chain passes through: wide horse stance, chest up and back.
HOLD = Pose(rl=(0, 0, 32), ll=(0, 0, -32), torso=(-16, 12, 0), head=(-22, 0, 0), head_pos=(0, 1.0, 1.8),
            **ARMS_IN)

WINDUP = Clip("fire_breathing_windup", 1.0, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # settle: the feet step out and the stance starts to sink, the chin drops before the breath
    (0.3, Pose(rl=(0, 0, 20), ll=(0, 0, -20), torso=(6, -10, 0), head=(15, -6, 0), head_pos=(0, -0.8, -0.5)),
     {"*": "easeInOutCubic", "head": "easeInOutSine"}),
    # the long inhale: chest rises and arches, chin lifts, the stance widens
    (0.75, HOLD.but(rl=(0, 0, 29), ll=(0, 0, -29), torso=(-13, 9, 0), head=(-18, 3, 0), head_pos=(0, 0.8, 1.4)),
     "easeOutSine"),
    (1.0, HOLD, None),
])

LOOP = Clip("fire_breathing_charge_loop", 2.0, [
    (0.0, HOLD, "easeInOutSine"),
    # the breath keeps filling: deeper arch and stance, then eases back, the head sways a little
    (1.0, HOLD.but(rl=(0, 0, 35), ll=(0, 0, -35), torso=(-20, -6, 0), head=(-26, 8, 0),
                   head_pos=(0, 1.4, 2.2), ra=(-4, 0, 5), la=(-4, 0, -5)), "easeInOutSine"),
    (2.0, HOLD, None),
], loop=True)


def exhale(lead, rear, torso_pitch, torso_yaw, head_pitch, push, roll=15):
    """The exhale lunge: left foot forward in a bow stance (lead leg forward, rear leg back, both
    rolled for width), torso snapped forward and twisted, head thrust forward ``push`` px and down."""
    return Pose(ll=(-lead, 0, -roll), rl=(rear, 0, roll), torso=(torso_pitch, torso_yaw, 0),
                head=(head_pitch, 0, 0), head_pos=(0, -1.5, -push), **ARMS_OUT)


SNAP = {"*": "easeOutExpo", "head": "easeOutCirc"}

# L: the cone. Peak 2 ticks in, held while the cone lives (10 ticks), long follow-through.
CONE = exhale(40, 35, 18, -38, 26, 5.0)
RELEASE = Clip("fire_breathing_release", 1.5, [
    (0.0, HOLD, SNAP),
    (0.1, CONE, "easeInOutSine"),
    (0.6, CONE.but(torso=(19, -42, 0), head=(28, -6, 0), head_pos=(0, -1.8, -5.6)), "easeInOutCubic"),
    # follow-through: the breath is spent, the stance rises, the head comes back
    (1.0, Pose(ll=(-20, 0, -8), rl=(17, 0, 8), torso=(8, -18, 0), head=(10, -3, 0), head_pos=(0, -0.6, -2)),
     "easeInOutSine"),
    (1.5, NEUTRAL, None),
])

# R: the wall of breath. Deeper, harder, held while the wall lives (20 ticks); the head sweeps along
# the wall's width (an offset on the look: the wall itself is fixed where it was breathed).
WALL_PEAK = exhale(44, 38, 20, -45, 30, 6.5)
WALL = Clip("fire_breathing_wall_release", 2.0, [
    (0.0, HOLD, SNAP),
    (0.1, WALL_PEAK.but(head=(30, -20, 0)), "easeInOutSine"),
    (0.6, WALL_PEAK.but(torso=(21, -38, 0), head=(32, 0, 0), head_pos=(0, -1.8, -7.0)), "easeInOutSine"),
    (1.1, WALL_PEAK.but(torso=(19, -30, 0), head=(29, 20, 0)), "easeInOutCubic"),
    (1.5, Pose(ll=(-22, 0, -8), rl=(19, 0, 8), torso=(9, -12, 0), head=(10, 8, 0), head_pos=(0, -0.7, -2.5)),
     "easeInOutSine"),
    (2.0, NEUTRAL, None),
])

# shift: the smokescreen. A short, softer puff: a shallower lunge, the head nods forward, quick recovery.
PUFF = exhale(28, 24, 12, -26, 18, 3.5, roll=12)
SMOKE = Clip("fire_breathing_smoke_release", 1.0, [
    (0.0, HOLD, {"*": "easeOutCirc", "head": "easeOutQuart"}),
    (0.1, PUFF, "easeInOutSine"),
    (0.3, PUFF.but(torso=(11, -22, 0), head=(16, 6, 0), head_pos=(0, -1.2, -3.0)), "easeInOutCubic"),
    (0.65, Pose(ll=(-12, 0, -5), rl=(10, 0, 5), torso=(4, -8, 0), head=(6, 2, 0), head_pos=(0, -0.4, -1)),
     "easeInOutSine"),
    (1.0, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, WALL, SMOKE], "signature": True}]
