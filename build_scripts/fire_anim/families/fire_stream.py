"""Fire Stream (ability 2). Fire spec: "Lead palm open and extended, rear hand supporting at the
elbow, steady forward pressure. Iroh's posture." Pose reference FA-15 (low wide lunge, lead arm
extended, fingers open). Northern Shaolin read: the windup draws both hands back to the hip with an
inhale and a long anticipation, then presses them out into a low right-lead bow stance; the rear
(left) hand comes forward and in under the lead forearm (arm yaw + = toward the player's right =
inward for the left arm), the nearest a rigid arm gets to "supporting at the elbow". The charge
loop is a slow breath that PUSHES: the stance sinks, the torso leans in and the lead palm presses
forward on the out-breath. The release is an explosive easeOutExpo thrust (2 ticks), a small recoil
as the torrent leaves, steady pressure held, then a long recovery.

strikeSeconds is 0.2 (FireStream.STRIKE_SECONDS): the release first cocks the hands back to the hip for
0.1 s, the punch lands at full extension on 0.2 s and the server resolves the jet on that tick (DelayedCasts,
as Fire Whip), so the flame leaves the extended fist, not the chest.
"""
from rig import Clip, Pose, NEUTRAL


def ease(arms, lower, head):
    return {"*": arms, "right_leg": lower, "left_leg": lower, "body": lower, "head": head}


# Lead (right) leg forward, rear (left) leg back, both rolled out for width. Sized for the game
# camera (in-game recording: renderer-sized poses read MILD), so the lunge is a real bow stance.
def lunge(lead, rear, width=15):
    return dict(rl=(-lead, 0, width), ll=(rear, 0, -width))


# Inhale: both hands fully drawn back to the hips, chest open, chin up, weight back.
GATHER = Pose(ra=(40, 0, 10), la=(40, 0, -10), torso=(-8, 20, 0), head=(-15, 6, 0), **lunge(12, 10, 8))
# Iroh's hold: lead palm out at shoulder height, rear hand forward and in under the lead forearm.
HOLD = Pose(ra=(-84, 0, 0), la=(-64, 40, 0), torso=(12, -32, 0), head=(14, 0, 0), **lunge(36, 32, 12))

WINDUP = Clip("fire_stream_windup", 0.8, [
    (0.0, NEUTRAL, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.35, GATHER, ease("easeOutBack", "easeOutCubic", "easeOutExpo")),
    # press out into the lunge, the lead palm overshooting forward (easeOutBack) then settling
    (0.6, HOLD.but(ra=(-92, 0, 0), la=(-70, 44, 0), torso=(16, -36, 0), head=(18, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.8, HOLD, None),
])

PUSH = HOLD.but(ra=(-92, 0, 0), la=(-70, 46, 0), torso=(18, -36, 0), head=(20, -2, 0), **lunge(40, 35, 15))
LOOP = Clip("fire_stream_charge_loop", 1.6, [
    (0.0, HOLD, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.8, PUSH, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.6, HOLD, None),
], loop=True)

THRUST = Pose(ra=(-90, 0, 0), la=(-76, 44, 0), torso=(20, -42, 0), head=(22, 0, 0), **lunge(42, 36, 15))
# The strike beat of the release (seconds): the server resolves the jet here (FireStream.STRIKE_SECONDS),
# on the key where the punch lands at full extension. Before it, 0.1 s of cock-back (both hands drawn to the hip).
RELEASE = Clip("fire_stream_release", 2.7, [
    # anticipation: the palms draw back to the hip with the torso wound (Northern Shaolin: cock, then explode);
    # the charge orb stays lit on the palm through it (ChargeEmberCue afterglow)
    (0.0, HOLD, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.1, GATHER, ease("easeOutExpo", "easeOutExpo", "easeOutExpo")),
    # the punch: sharp and explosive, the palm lands at full extension on 0.2 s and the jet is out that tick
    (0.2, THRUST, ease("easeOutElastic", "easeOutCubic", "easeOutExpo")),
    # the torrent leaves: the lead arm kicks up, the head snaps back with the recoil
    (0.3, THRUST.but(ra=(-104, 0, 0), la=(-80, 44, 0), torso=(12, -42, 0), head=(0, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # steady forward pressure: the line is held and leans back in
    (0.6, THRUST.but(ra=(-92, 0, 0), torso=(18, -38, 0), head=(18, 0, 0)),
     ease("easeInOutCubic", "easeInOutSine", "easeInOutSine")),
    # the torrent keeps flowing for the whole hold (FireStreamCurve.FULL_FLOW_TICKS): the line is held, pressing in
    (1.4, THRUST.but(ra=(-96, 0, 0), torso=(16, -40, 0), head=(16, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (2.1, THRUST.but(ra=(-92, 0, 0), torso=(18, -38, 0), head=(18, 0, 0)),
     ease("easeInOutCubic", "easeInOutSine", "easeInOutSine")),
    (2.4, Pose(ra=(-30, 0, 4), la=(-20, 15, -4), torso=(6, -12, 0), head=(6, 0, 0), **lunge(16, 14, 5)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (2.7, NEUTRAL, None),
])

# The fire pillar (SHIFT variant, FireStreamPillar): from the hold stance the weight sinks and both hands are drawn low
# and back (the anticipation), then flung up and out with open palms (arms overhead, chest open, chin up), and swept
# down and across into a deep bow stance on 0.25 s (FireStreamPillar.STRIKE_SECONDS): the columns erupt on the
# downward sweep. The stance is held while the columns stand, then a slow recovery.
SINK = Pose(ra=(42, 0, 28), la=(42, 0, -28), torso=(12, -20, 0), head=(10, -8, 0), **lunge(26, 22, 20))
FLING = Pose(ra=(-172, 0, 38), la=(-172, 0, -38), torso=(-14, 24, 0), head=(-22, 6, 0), **lunge(10, 8, 16))
SLAM = Pose(ra=(-48, -32, 6), la=(-48, 32, -6), torso=(34, -26, 0), head=(26, 0, 0), **lunge(38, 34, 20))
PILLAR_RELEASE = Clip("fire_stream_pillar_release", 2.4, [
    (0.0, HOLD, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # a short raise: both arms thrown up and out, palms open, the head leading up (0.1 s)
    (0.1, FLING, ease("easeOutExpo", "easeOutCubic", "easeOutExpo")),
    # a held beat at the top (0.05 s), then the sweep down and across: the hands land on 0.25 s, the strike
    (0.15, FLING.but(ra=(-176, 0, 42), la=(-176, 0, -42), torso=(-16, 28, 0), head=(-24, 8, 0)),
     ease("easeInQuint", "easeInCubic", "easeInCubic")),
    (0.25, SLAM, ease("easeOutCubic", "easeOutCubic", "easeOutExpo")),
    (1.4, SLAM.but(ra=(-44, -28, 6), la=(-44, 28, -6), torso=(30, -22, 0), head=(22, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.9, Pose(ra=(-20, -10, 4), la=(-20, 10, -4), torso=(8, -10, 0), head=(8, 0, 0), **lunge(14, 12, 8)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (2.4, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, PILLAR_RELEASE], "signature": False}]
