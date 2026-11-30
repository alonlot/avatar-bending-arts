"""Blazing Ring (ability 5): the low spin kick, a signature move. Northern Shaolin read: the windup
steps wide, counter-twists, then drops into a crouch stance (pu bu: sitting on the left leg, the
right leg stretched out to the side) with the torso coiled right-shoulder-back and the left hand
reaching for the floor (FA-11 "spinning on one hand and foot"). The release snaps the sweeping leg
straight out and drives a full 360-degree front sweep with the body bone's yaw, low on the
supporting leg, the arms flung wide; once round it rises into a bow-stance guard. The Sun Warrior
release lunges into FA-10: one palm raised overhead, the other arm level out to the side.

Sign notes: JSON body yaw - turns the right side FORWARD (a front sweep with the right leg); torso
JSON yaw + = right shoulder back (the coil), - = right shoulder forward (the unwind)."""
from rig import Clip, Pose, NEUTRAL

# Windup end == release start: the coiled crouch stance (pu bu).
COIL = Pose(ra=(25, 0, 62), la=(-45, 0, -30), rl=(-20, 0, 45), ll=(-50, 0, -12),
            torso=(18, 40, 0), head=(10, -12, 0))

WINDUP = Clip("blazing_ring_windup", 0.9, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # step wide, hands up to guard, a small counter-twist the OTHER way (anticipation of the coil)
    (0.3, Pose(ra=(-70, 0, 25), la=(-55, 0, -20), rl=(0, 0, 18), ll=(-10, 0, -14),
               torso=(4, -15, 0), head=(-4, 6, 0)), "easeInOutCubic"),
    # sinking onto the left leg, the torso winding right-shoulder-back, the right arm swinging back
    (0.65, Pose(ra=(15, 0, 55), la=(-50, 0, -25), rl=(-15, 0, 38), ll=(-42, 0, -12),
                torso=(14, 30, 0), head=(8, -8, 0)), {"*": "easeOutCirc", "head": "easeInOutSine"}),
    (0.9, COIL, None),
])

# The sweep: the leg snaps fully out to the side, the body dropped onto the supporting leg, the
# arms flung wide (left hand low toward the floor), the torso unwinding, the spin well under way.
SWEEP = Pose(ra=(0, 0, 85), la=(-18, 0, -62), rl=(-5, 0, 68), ll=(-58, 0, -14),
             torso=(22, -20, 0), head=(12, 0, 0))
SWEEP_END = SWEEP.but(ra=(-10, 0, 80), la=(-25, 0, -55), torso=(20, -35, 0), head=(10, 14, 0))
# Rising out of the sweep onto the supporting leg into a left bow-stance guard, lead palm forward
# (follow-through); the left leg stays the front leg so no sole sweeps through the ground.
GUARD = Pose(ra=(-40, 0, 20), la=(-80, 0, -10), rl=(30, 0, 10), ll=(-35, 0, -8),
             torso=(8, 15, 0), head=(4, -8, 0))

RELEASE = Clip("blazing_ring_release", 1.4, [
    (0.0, COIL.but(body_rot=(0, 0, 0)), {"*": "easeOutExpo", "body": "linear"}),
    (0.15, SWEEP.but(body_rot=(0, -140, 0)), {"*": "easeInOutSine", "body": "easeOutQuad"}),
    # a full turn, held at 360 by a 'step' key (360 == 0 on screen) so it never unwinds
    (0.6, SWEEP_END.but(body_rot=(0, -360, 0)), {"*": "linear", "body": "step"}),
    (0.65, SWEEP_END, {"*": "easeInOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.95, GUARD, "easeInOutSine"),
    (1.4, NEUTRAL, None),
])

# FA-10: low lunge, right palm raised overhead, left arm level out to its side; eyes on the left hand.
CIRCLE = Pose(ra=(-170, 0, 15), la=(0, 0, -90), rl=(-45, 0, 10), ll=(40, 0, -12),
              torso=(6, 25, 0), head=(-6, -16, 0))
SUN_RELEASE = Clip("blazing_ring_sun_warrior_release", 1.1, [
    (0.0, COIL, {"*": "easeOutExpo", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.2, CIRCLE, "easeInOutSine"),
    # the circle hangs: the stance sinks a touch deeper, the palms press outward
    (0.6, CIRCLE.but(ra=(-165, 0, 20), la=(-4, 0, -86), rl=(-48, 0, 11), ll=(43, 0, -12),
                     torso=(8, 20, 0), head=(-4, -12, 0)), "easeInOutCubic"),
    (1.1, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, SUN_RELEASE], "signature": True}]
