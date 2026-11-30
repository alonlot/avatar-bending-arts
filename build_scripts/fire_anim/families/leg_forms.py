"""Leg Forms (ability 9): the kicking forms. Northern Shaolin read: the windup sinks into a bow
stance, then rises onto the left leg into FA-3's chamber (kicking leg raised, lead arm punched
forward, rear fist at the shoulder, torso leaning back). From there:
  * leg_forms_release - the somersault: a backflip on a rising arc, the kicking leg driving up
    overhead (FA-12) at the strike, one full backward revolution of the body bone (JSON body X
    -360, held by a 'step' key), landing in a low bow stance;
  * leg_forms_spiral_release - the jumping tornado kick: one full turn about the vertical axis,
    the leg swung out level at the strike, landing in a crouch;
  * leg_forms_dropkick_release - airborne downward double-leg dropkick (FA-13): the body leans
    well back about the hips, both legs thrust forward-down, arms flung out for balance;
  * leg_forms_fire_bomb_release - the downward explosive thrust: the raised leg stamps straight
    down into a deep horse stance, the body slams low, arms flung out wide.

Sign notes: JSON body X + = forward lean (the loader negates it), so a BACKflip goes toward -X."""
from rig import Clip, Pose, NEUTRAL, ground_drop

# Windup end == every release start: FA-3 one-leg chamber.
CHAMBER = Pose(ra=(-30, 0, 30), la=(-88, 0, -8), rl=(-65, 0, 6), ll=(4, 0, -4),
               torso=(-10, -12, 0), head=(6, 6, 0))

WINDUP = Clip("leg_forms_windup", 0.7, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # sink into a long bow stance, coiling the torso
    (0.3, Pose(ra=(-60, 0, 10), la=(-40, 0, -20), rl=(-35, 0, 8), ll=(30, 0, -10),
               torso=(10, 20, 0), head=(6, -6, 0)), {"*": "easeInOutCubic", "left_arm": "easeOutCirc"}),
    # rise onto the left leg, the knee driving up, the lead fist punching out
    (0.55, Pose(ra=(-35, 0, 28), la=(-80, 0, -10), rl=(-55, 0, 6), ll=(2, 0, -4),
                torso=(-6, -8, 0), head=(4, 4, 0)), "easeOutCirc"),
    (0.7, CHAMBER, None),
])


def landed(p):
    """The same pose with its grounded body height written explicitly (for airborne clips' keys)."""
    return p.but(body_y=ground_drop(p))


# Low bow-stance landing every airborne kick comes down into, then the guard it rises to.
LAND = Pose(ra=(-50, 0, 30), la=(-40, 0, -40), rl=(-40, 0, 10), ll=(35, 0, -12),
            torso=(16, 10, 0), head=(8, -4, 0))
GUARD = Pose(ra=(-70, 0, 10), la=(-35, 0, -25), rl=(-20, 0, 8), ll=(15, 0, -8),
             torso=(4, -8, 0), head=(2, 6, 0))

# --- somersault: the leg drives up overhead as the body flips back on a rising arc
FLASH = Pose(ra=(-20, 0, 50), la=(-30, 0, -50), rl=(-105, 0, 4), ll=(25, 0, -4),
             torso=(-10, -18, 0), head=(-15, 8, 0), body_rot=(-70, 0, 0), body_y=6.0)
TUCK = Pose(ra=(-60, 0, 10), la=(-60, 0, -10), rl=(-80, 0, 6), ll=(-70, 0, -6),
            torso=(18, 6, 0), head=(10, 0, 0), body_rot=(-210, 0, 0), body_y=10.0)
SOMERSAULT = Clip("leg_forms_release", 1.1, [
    (0.0, CHAMBER, {"*": "easeOutExpo", "body": "easeOutCubic"}),
    (0.2, FLASH, {"*": "easeInOutSine", "body": "easeInOutSine"}),
    (0.4, TUCK, {"*": "easeOutCubic", "body": "easeInCubic"}),
    # touch-down on the full turn: -360 held by a 'step' key, never unwound
    (0.65, landed(LAND).but(body_rot=(-360, 0, 0)), {"*": "linear", "body": "step"}),
    (0.7, LAND, {"*": "easeInOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.9, GUARD, "easeInOutSine"),
    (1.1, NEUTRAL, None),
])

# --- tornado kick: jump, turn, the leg comes round level at the strike
WHIP = Pose(ra=(-30, 0, 60), la=(-85, 0, -20), rl=(-95, 0, 30), ll=(20, 0, -10),
            torso=(-14, 30, 0), head=(6, -20, 0), body_rot=(0, 180, 0), body_y=5.0)
SPIRAL = Clip("leg_forms_spiral_release", 1.1, [
    (0.0, CHAMBER, {"*": "easeOutExpo", "body": "easeOutCubic"}),
    (0.2, WHIP, {"*": "easeInOutSine", "body": "easeInQuad"}),
    (0.5, landed(LAND).but(body_rot=(0, 360, 0)), {"*": "linear", "body": "step"}),
    (0.55, LAND, {"*": "easeInOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.85, GUARD, "easeInOutSine"),
    (1.1, NEUTRAL, None),
])

# --- dropkick: both legs thrust forward-down, the body leaning far back
THRUST = Pose(ra=(-30, 0, 60), la=(-30, 0, -60), rl=(-24, 0, 5), ll=(-22, 0, -5),
              torso=(8, 15, 0), head=(14, 0, 0), body_rot=(-50, 0, 0), body_y=4.0)
DROPKICK = Clip("leg_forms_dropkick_release", 0.95, [
    (0.0, CHAMBER, {"*": "easeOutExpo", "body": "easeOutCubic"}),
    (0.15, THRUST, "easeInOutSine"),
    (0.35, THRUST.but(ra=(-20, 0, 70), la=(-20, 0, -70), rl=(-28, 0, 5), ll=(-26, 0, -5),
                      torso=(10, -10, 0), head=(12, 4, 0), body_rot=(-55, 0, 0), body_y=2.5),
     {"*": "easeInCubic", "right_arm": "easeInOutSine", "left_arm": "easeInOutSine"}),
    (0.55, LAND, {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.75, GUARD, "easeInOutSine"),
    (0.95, NEUTRAL, None),
])

# --- fire bomb: the raised leg stamps down into a deep horse stance, arms flung out wide
SLAM = Pose(ra=(5, 0, 88), la=(5, 0, -88), rl=(-15, 0, 40), ll=(-10, 0, -40),
            torso=(22, 8, 0), head=(14, 0, 0))
BOMB = Clip("leg_forms_fire_bomb_release", 0.9, [
    (0.0, CHAMBER, {"*": "easeInQuart", "right_arm": "easeOutExpo", "left_arm": "easeOutExpo",
                    "head": "easeOutExpo", "torso": "easeOutExpo"}),
    (0.15, SLAM, {"*": "easeOutCubic", "right_arm": "easeOutElastic", "left_arm": "easeOutElastic"}),
    (0.4, SLAM.but(ra=(0, 0, 82), la=(0, 0, -82), rl=(-12, 0, 42), ll=(-8, 0, -42),
                   torso=(18, -6, 0), head=(10, 6, 0)), "easeInOutSine"),
    (0.65, Pose(ra=(-40, 0, 30), la=(-40, 0, -30), rl=(0, 0, 14), ll=(0, 0, -14),
                torso=(4, 4, 0), head=(2, -2, 0)), "easeInOutSine"),
    (0.9, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [SOMERSAULT, SPIRAL, DROPKICK, BOMB],
           "airborne_ok": {"leg_forms_release", "leg_forms_spiral_release", "leg_forms_dropkick_release"}}]
