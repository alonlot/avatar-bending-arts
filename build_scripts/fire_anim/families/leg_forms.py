"""Leg Forms (ability 9): the kicking forms. Northern Shaolin read: the windup sinks into a bow
stance, then rises onto the left leg into FA-3's chamber (kicking leg raised, lead arm punched
forward, rear fist chambered, torso leaning back). From there:
  * leg_forms_release - the somersault: a backflip on a rising arc, the kicking leg driving up
    overhead (FA-12) at the strike, one full backward revolution of the body bone (JSON body X
    -360, held by a 'step' key), landing in a low bow stance;
  * leg_forms_spiral_release - the jumping tornado kick: one full turn about the vertical axis,
    the leg swung out level at the strike, landing in a crouch;
  * leg_forms_dropkick_release - airborne downward double-leg dropkick (FA-13): the body leans
    well back about the hips, both legs thrust forward-down, arms flung out for balance;
  * leg_forms_fire_bomb_release - the downward explosive thrust: the raised leg stamps straight
    down into a deep horse stance, the body slams low, arms flung out wide.

  * leg_forms_wave_release - the GROUNDED primary: a standing chambered kick. A low crouch with the
    knee up (0.15 s), then a straight side-front kick with the sole forward at the strike
    (WAVE_STRIKE_SECONDS = 0.35); the server sends a long low sheet of fire off the foot on that beat.

Sizes follow the in-game measurement (poses read MILD from the recorder camera): bow stances use
leg pitch about -40 / +35 plus roll 15, horse stance roll 35+, torso yaw 35-50 on the strike
beats, head offsets 15-25, kicking legs at pitch -90 or beyond.

Sign notes: JSON body X + = forward lean (the loader negates it), so a BACKflip goes toward -X."""
from rig import Clip, Pose, NEUTRAL, ground_drop

ARMS_BACK = {"right_arm": "easeOutBack", "left_arm": "easeOutBack"}


def ease(base, **over):
    d = {"*": base}
    d.update(over)
    return d


# Windup end == every release start: FA-3 one-leg chamber.
CHAMBER = Pose(ra=(35, 0, 20), la=(-95, 0, -8), rl=(-80, 0, 6), ll=(4, 0, -4),
               torso=(-12, -30, 0), head=(15, 18, 0))

WINDUP = Clip("leg_forms_windup", 0.7, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # sink into a long bow stance, coiling the torso, rear fist chambered
    (0.3, Pose(ra=(30, 0, 15), la=(-60, 0, -25), rl=(-40, 0, 15), ll=(35, 0, -15),
               torso=(14, 40, 0), head=(15, -20, 0)), ease("easeInOutCubic", left_arm="easeOutCirc")),
    # rise onto the left leg, the knee driving up, the lead fist punching out
    (0.55, Pose(ra=(30, 0, 22), la=(-90, 0, -10), rl=(-70, 0, 6), ll=(2, 0, -4),
                torso=(-10, -22, 0), head=(12, 12, 0)), ease("easeOutCirc", **ARMS_BACK)),
    (0.7, CHAMBER, None),
])


def landed(p):
    """The same pose with its grounded body height written explicitly (for airborne clips' keys)."""
    return p.but(body_y=ground_drop(p))


# Low bow-stance landing every airborne kick comes down into, then the guard it rises to.
LAND = Pose(ra=(-80, 0, 40), la=(-50, 0, -55), rl=(-40, 0, 15), ll=(35, 0, -15),
            torso=(18, 35, 0), head=(15, -18, 0))
GUARD = Pose(ra=(-95, 0, 5), la=(25, 0, -15), rl=(-30, 0, 12), ll=(25, 0, -12),
             torso=(8, -30, 0), head=(8, 15, 0))

# --- somersault: the leg drives up overhead as the body flips back on a rising arc
FLASH = Pose(ra=(-10, 0, 80), la=(-20, 0, -80), rl=(-120, 0, 4), ll=(25, 0, -4),
             torso=(-12, -35, 0), head=(-22, 10, 0), body_rot=(-70, 0, 0), body_y=6.0)
TUCK = Pose(ra=(-70, 0, 10), la=(-70, 0, -10), rl=(-90, 0, 6), ll=(-80, 0, -6),
            torso=(20, 15, 0), head=(20, 0, 0), body_rot=(-210, 0, 0), body_y=10.0)
SOMERSAULT = Clip("leg_forms_release", 0.9, [
    (0.0, CHAMBER, ease("easeOutExpo", body="easeOutCubic", **ARMS_BACK)),
    (0.2, FLASH, "easeInOutSine"),
    (0.4, TUCK, ease("easeOutCubic", body="easeInCubic")),
    # touch-down on the full turn: -360 held by a 'step' key, never unwound
    (0.55, landed(LAND).but(body_rot=(-360, 0, 0)), ease("linear", body="step")),
    (0.6, LAND, ease("easeInOutCubic", **ARMS_BACK)),
    (0.75, GUARD, "easeInOutSine"),
    (0.9, NEUTRAL, None),
])

# --- tornado kick: jump, turn, the leg comes round level at the strike
WHIP = Pose(ra=(-20, 0, 85), la=(-95, 0, -15), rl=(-100, 0, 35), ll=(20, 0, -10),
            torso=(-15, 45, 0), head=(10, -25, 0), body_rot=(0, 180, 0), body_y=5.0)
SPIRAL = Clip("leg_forms_spiral_release", 0.9, [
    (0.0, CHAMBER, ease("easeOutExpo", body="easeOutCubic", **ARMS_BACK)),
    (0.2, WHIP, ease("easeInOutSine", body="easeInQuad")),
    (0.45, landed(LAND).but(body_rot=(0, 360, 0)), ease("linear", body="step")),
    (0.5, LAND, ease("easeInOutCubic", **ARMS_BACK)),
    (0.75, GUARD, "easeInOutSine"),
    (0.9, NEUTRAL, None),
])

# --- dropkick: both legs thrust forward-down, the body leaning far back, chin tucked
THRUST = Pose(ra=(-35, 0, 85), la=(-35, 0, -85), rl=(-30, 0, 6), ll=(-28, 0, -6),
              torso=(15, 35, 0), head=(22, 0, 0), body_rot=(-50, 0, 0), body_y=4.0)
DROPKICK = Clip("leg_forms_dropkick_release", 0.95, [
    (0.0, CHAMBER, ease("easeOutExpo", body="easeOutCubic", **ARMS_BACK)),
    (0.15, THRUST, "easeInOutSine"),
    (0.35, THRUST.but(ra=(-20, 0, 92), la=(-20, 0, -92), rl=(-34, 0, 6), ll=(-32, 0, -6),
                      torso=(16, -15, 0), head=(18, 15, 0), body_rot=(-55, 0, 0), body_y=2.5),
     ease("easeInCubic", right_arm="easeInOutSine", left_arm="easeInOutSine")),
    (0.55, LAND, ease("easeOutCubic", **ARMS_BACK)),
    (0.75, GUARD, "easeInOutSine"),
    (0.95, NEUTRAL, None),
])

# --- fire bomb: the raised leg stamps down into a deep horse stance, arms flung out wide
SLAM = Pose(ra=(5, 0, 92), la=(5, 0, -92), rl=(-15, 0, 40), ll=(-10, 0, -40),
            torso=(20, 38, 0), head=(22, -15, 0))
BOMB = Clip("leg_forms_fire_bomb_release", 0.9, [
    (0.0, CHAMBER, ease("easeInQuart", right_arm="easeOutExpo", left_arm="easeOutExpo",
                        head="easeOutExpo", torso="easeOutExpo")),
    (0.15, SLAM, ease("easeOutCubic", right_arm="easeOutElastic", left_arm="easeOutElastic")),
    (0.4, SLAM.but(ra=(0, 0, 86), la=(0, 0, -86), rl=(-12, 0, 42), ll=(-8, 0, -42),
                   torso=(16, -15, 0), head=(12, 18, 0)), "easeInOutSine"),
    (0.65, Pose(ra=(-45, 0, 30), la=(-45, 0, -30), rl=(0, 0, 16), ll=(0, 0, -16),
                torso=(4, 8, 0), head=(4, -6, 0)), "easeInOutSine"),
    (0.9, NEUTRAL, None),
])

# --- kick wave (grounded primary): chamber low, then a straight kick, sole forward, body leaning back
CROUCH = Pose(ra=(25, 0, 30), la=(-75, 0, -18), rl=(-58, 0, 8), ll=(32, 0, -14),
              torso=(10, -28, 0), head=(14, 12, 0))
KICK = Pose(ra=(8, 0, 78), la=(-30, 0, -70), rl=(-94, 0, 12), ll=(6, 0, -4),
            torso=(-16, -38, 0), head=(-6, 18, 0))
WAVE = Clip("leg_forms_wave_release", 0.95, [
    (0.0, CHAMBER, ease("easeOutCubic", **ARMS_BACK)),
    # the chamber: sink low, the kicking knee tight against the body, the lead hand guarding
    # (the easing on a key shapes the segment that LEAVES it: this one is the snap out to the kick)
    (0.15, CROUCH, ease("easeOutExpo", right_arm="easeOutBack", left_arm="easeOutBack", torso="easeOutCubic")),
    # the strike beat (WAVE_STRIKE_SECONDS = 0.35): the leg is straight out, sole forward
    (0.35, KICK, "easeInOutSine"),
    # the leg holds out while the sheet runs, then comes back down into the guard
    (0.55, KICK.but(rl=(-86, 0, 12), ra=(6, 0, 70), la=(-22, 0, -64), torso=(-12, -30, 0), head=(-2, 14, 0)),
     "easeInOutSine"),
    (0.75, GUARD, "easeInOutCubic"),
    (0.95, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [SOMERSAULT, SPIRAL, DROPKICK, BOMB, WAVE],
           "airborne_ok": {"leg_forms_release", "leg_forms_spiral_release", "leg_forms_dropkick_release"}}]
