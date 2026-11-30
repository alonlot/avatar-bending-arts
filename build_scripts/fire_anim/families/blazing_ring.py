"""Blazing Ring (ability 5): the low spin kick, a signature move. Northern Shaolin read: the windup
steps wide, counter-twists, then drops into a crouch stance (pu bu: sitting on the left leg, the
right leg stretched out to the side) with the torso coiled right-shoulder-back and the left hand
reaching for the floor (FA-11 "spinning on one hand and foot"). The release snaps the sweeping leg
straight out and drives a full 360-degree front sweep with the body bone's yaw, low on the
supporting leg, the arms flung wide; once round it rises into a left bow-stance guard. The Sun
Warrior release lunges into FA-10: one palm raised overhead, the other arm level out to the side.

Sizes follow the in-game measurement (poses read MILD from the recorder camera): bow stances use
leg pitch about -40 / +35 plus roll 15, torso yaw 35-50 on the strike beats, head offsets 15-25.

Sign notes: JSON body yaw - turns the right side FORWARD (a front sweep with the right leg); torso
JSON yaw + = right shoulder back (the coil), - = right shoulder forward (the unwind)."""
from rig import Clip, Pose, NEUTRAL

ARMS_BACK = {"right_arm": "easeOutBack", "left_arm": "easeOutBack"}


def ease(base, **over):
    d = {"*": base}
    d.update(over)
    return d


# Windup end == release start: the coiled crouch stance (pu bu).
COIL = Pose(ra=(40, 0, 75), la=(-50, 0, -35), rl=(-20, 0, 45), ll=(-50, 0, -12),
            torso=(20, 48, 0), head=(18, -22, 0))

WINDUP = Clip("blazing_ring_windup", 0.9, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # step wide, hands up to guard, a counter-twist the OTHER way (anticipation of the coil)
    (0.3, Pose(ra=(-95, 0, 25), la=(-80, 0, -20), rl=(0, 0, 30), ll=(-10, 0, -30),
               torso=(6, -28, 0), head=(-15, 18, 0)), ease("easeInOutCubic", **ARMS_BACK)),
    # sinking onto the left leg, the torso winding right-shoulder-back, the right arm swinging back
    (0.65, Pose(ra=(35, 0, 70), la=(-55, 0, -30), rl=(-15, 0, 38), ll=(-42, 0, -12),
                torso=(16, 40, 0), head=(15, -20, 0)), ease("easeOutCirc", head="easeInOutSine")),
    (0.9, COIL, None),
])

# The sweep: the leg snaps fully out to the side, the body dropped onto the supporting leg, the
# arms flung wide (left hand low toward the floor), the torso unwinding hard, chin tucked.
SWEEP = Pose(ra=(0, 0, 95), la=(-20, 0, -75), rl=(-5, 0, 68), ll=(-58, 0, -14),
             torso=(22, -40, 0), head=(20, -10, 0))
SWEEP_END = SWEEP.but(ra=(-10, 0, 88), la=(-25, 0, -65), torso=(20, -45, 0), head=(15, 22, 0))
# Rising out of the sweep onto the supporting leg into a left bow-stance guard: lead palm fully
# extended, rear fist chambered at the hip (follow-through). The left leg stays the front leg so no
# sole sweeps through the ground on the way up.
GUARD = Pose(ra=(25, 0, 15), la=(-95, 0, -5), rl=(35, 0, 15), ll=(-40, 0, -15),
             torso=(14, 40, 0), head=(8, -20, 0))

RELEASE = Clip("blazing_ring_release", 1.4, [
    (0.0, COIL.but(body_rot=(0, 0, 0)), ease("easeOutExpo", body="linear", **ARMS_BACK)),
    (0.15, SWEEP.but(body_rot=(0, -140, 0)), ease("easeInOutSine", body="easeOutQuad")),
    # a full turn, held at 360 by a 'step' key (360 == 0 on screen) so it never unwinds
    (0.6, SWEEP_END.but(body_rot=(0, -360, 0)), ease("linear", body="step")),
    (0.65, SWEEP_END, ease("easeInOutCubic", **ARMS_BACK)),
    (0.95, GUARD, "easeInOutSine"),
    (1.4, NEUTRAL, None),
])

# FA-10: low bow-stance lunge, right palm raised overhead, left arm level out to its side; the torso
# turned hard toward the level arm, the eyes on the left hand.
CIRCLE = Pose(ra=(-175, 0, 10), la=(0, 0, -90), rl=(-42, 0, 15), ll=(38, 0, -15),
              torso=(14, 40, 0), head=(-18, -22, 0))
SUN_RELEASE = Clip("blazing_ring_sun_warrior_release", 1.1, [
    (0.0, COIL, ease("easeOutExpo", **ARMS_BACK)),
    (0.2, CIRCLE, "easeInOutSine"),
    # the circle hangs: the stance sinks a touch deeper, the palms press outward
    (0.6, CIRCLE.but(ra=(-168, 0, 18), la=(-4, 0, -86), rl=(-45, 0, 15), ll=(40, 0, -15),
                     torso=(16, 34, 0), head=(-12, -16, 0)), "easeInOutCubic"),
    (1.1, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, SUN_RELEASE], "signature": True}]
