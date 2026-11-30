"""Fire Stream (ability 2). Fire spec: "Lead palm open and extended, rear hand supporting at the
elbow, steady forward pressure. Iroh's posture." Pose reference FA-15 (low wide lunge, lead arm
extended, fingers open). Northern Shaolin read: the windup draws both hands back to the hip with an
inhale and a long anticipation, then presses them out into a low right-lead bow stance; the rear
(left) hand comes forward and in under the lead forearm (arm yaw + = toward the player's right =
inward for the left arm), the nearest a rigid arm gets to "supporting at the elbow". The charge
loop is a slow breath that PUSHES: the stance sinks, the torso leans in and the lead palm presses
forward on the out-breath. The release is an explosive easeOutExpo thrust (2 ticks), a small recoil
as the torrent leaves, steady pressure held, then a long recovery.

strikeSeconds is 0 (FireStream.register): the jet is resolved and shown in the cast tick, so the
thrust lands at 0.1 s, as fast as the rig reads (2 ticks).
"""
from rig import Clip, Pose, NEUTRAL


def ease(arms, lower, head):
    return {"*": arms, "right_leg": lower, "left_leg": lower, "body": lower, "head": head}


# Lead (right) leg forward, rear (left) leg back, a little width.
def lunge(depth, width=6):
    return dict(rl=(-depth, 0, width), ll=(depth - 2, 0, -width))


GATHER = Pose(ra=(30, 0, 8), la=(30, 0, -8), torso=(-4, 12, 0), head=(-6, 4, 0), **lunge(10, 4))
HOLD = Pose(ra=(-84, 0, 0), la=(-64, 40, 0), torso=(10, -18, 0), head=(6, 0, 0), **lunge(30))

WINDUP = Clip("fire_stream_windup", 0.8, [
    (0.0, NEUTRAL, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # inhale: both hands drawn back to the hip, chest open, chin up, weight back
    (0.35, GATHER, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # press out into the lunge, lead palm reaching (a slight overshoot settles back)
    (0.6, HOLD.but(ra=(-90, 0, 0), la=(-68, 42, 0), torso=(12, -20, 0), head=(8, 0, 0)),
     ease("easeOutBack", "easeOutCubic", "easeOutCubic")),
    (0.8, HOLD, None),
])

PUSH = HOLD.but(ra=(-90, 0, 0), la=(-68, 44, 0), torso=(15, -20, 0), head=(9, -2, 0), **lunge(35))
LOOP = Clip("fire_stream_charge_loop", 1.6, [
    (0.0, HOLD, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (0.8, PUSH, ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.6, HOLD, None),
], loop=True)

THRUST = Pose(ra=(-90, 0, 0), la=(-76, 44, 0), torso=(20, -26, 0), head=(10, 0, 0), **lunge(42, 8))
RELEASE = Clip("fire_stream_release", 1.1, [
    (0.0, HOLD, ease("easeOutExpo", "easeOutExpo", "easeOutCubic")),
    (0.1, THRUST, ease("easeOutElastic", "easeOutCubic", "easeOutCubic")),
    # the torrent leaves: the lead arm kicks up a little, the head rocks back
    (0.2, THRUST.but(ra=(-100, 0, 0), la=(-78, 44, 0), torso=(14, -26, 0), head=(4, 0, 0)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    # steady forward pressure: the line is held and leans back in
    (0.5, THRUST.but(ra=(-92, 0, 0), torso=(17, -24, 0), head=(8, 0, 0)),
     ease("easeInOutCubic", "easeInOutSine", "easeInOutSine")),
    (0.8, Pose(ra=(-30, 0, 4), la=(-20, 15, -4), torso=(5, -8, 0), head=(3, 0, 0), **lunge(14, 3)),
     ease("easeInOutSine", "easeInOutSine", "easeInOutSine")),
    (1.1, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE], "signature": False}]
