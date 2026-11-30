"""Flame Charge (ability 10): deep launch crouch, arms flung back, body arrow-straight. Northern
Shaolin read: the windup swings the arms FORWARD first (the counter-move that loads them), then
whips them back as the body drops into a deep, long bow stance, torso low, chin up on the target.
The release (strike 0: the dash starts at the cast) pitches the whole body bone forward into an
arrow with the arms trailing; it stays an arrow for the server's dash (FlameChargeMath.DASH_TICKS
= 8 ticks = 0.4 s), then brakes into a low skid and recovers. The recoil blasts both palms forward
and low (FA-14) and is hurled backward, tipping back, then lands in a crouch.

Sizes follow the in-game measurement (poses read MILD from the recorder camera): bow stances use
leg pitch about -40 / +35 plus roll 15, torso yaw 35-50 on the beats, head offsets 15-25.

Sign notes: JSON body X + = whole body leaning FORWARD (the loader negates it)."""
from rig import Clip, Pose, NEUTRAL

ARMS_BACK = {"right_arm": "easeOutBack", "left_arm": "easeOutBack"}


def ease(base, **over):
    d = {"*": base}
    d.update(over)
    return d


# Windup end == every release start: the launch crouch.
CROUCH = Pose(ra=(95, 0, 18), la=(92, 0, -18), rl=(-55, 0, 12), ll=(50, 0, -12),
              torso=(36, -15, 0), head=(-22, 8, 0))

WINDUP = Clip("flame_charge_windup", 0.6, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # load: the arms swing fully forward, the weight rocks back, chin up to sight the target
    (0.25, Pose(ra=(-100, 0, 10), la=(-95, 0, -10), rl=(-25, 0, 8), ll=(20, 0, -8),
                torso=(-6, 35, 0), head=(-18, -15, 0)), ease("easeOutCirc", torso="easeInOutCubic")),
    # the arms whip back and the body drops into the long, deep stance
    (0.45, CROUCH.but(ra=(85, 0, 16), la=(82, 0, -16), torso=(32, -12, 0), head=(-20, 6, 0)),
     ease("easeInOutSine", **ARMS_BACK)),
    (0.6, CROUCH, None),
])

DASH_END = 0.4  # FlameChargeMath.DASH_TICKS (8) / 20: the arrow lasts exactly as long as the dash

ARROW = Pose(ra=(55, 0, 12), la=(55, 0, -12), rl=(8, 0, 2), ll=(16, 0, -2),
             torso=(0, -15, 0), head=(-22, 0, 0), body_rot=(68, 0, 0), body_y=1.0)
SKID = Pose(ra=(-95, 0, 35), la=(-40, 0, -55), rl=(-42, 0, 15), ll=(38, 0, -15),
            torso=(-10, 38, 0), head=(15, -18, 0))
SETTLE = Pose(ra=(-40, 0, 15), la=(-25, 0, -15), rl=(-25, 0, 10), ll=(20, 0, -10),
              torso=(4, 15, 0), head=(5, -8, 0))

RELEASE = Clip("flame_charge_release", 1.0, [
    (0.0, CROUCH, ease("easeOutExpo", **ARMS_BACK)),
    (0.1, ARROW, "easeInOutSine"),
    # mid-dash: the legs flutter, the torso trims the line
    (0.25, ARROW.but(ra=(62, 0, 14), la=(60, 0, -14), rl=(4, 0, 2), ll=(20, 0, -2),
                     torso=(0, 15, 0), head=(-20, 10, 0), body_rot=(70, 0, 0)), "easeInOutSine"),
    (DASH_END, ARROW.but(body_rot=(60, 0, 0), body_y=0.5, head=(-18, -6, 0)), ease("easeOutCirc", **ARMS_BACK)),
    (0.55, SKID, "easeInOutSine"),
    (0.75, SETTLE, "easeInOutSine"),
    (1.0, NEUTRAL, None),
])

# FA-14: both palms pressed forward and low, the blast hurls the body back; chin tucked behind it.
BLAST = Pose(ra=(-60, 0, 18), la=(-60, 0, -18), rl=(-40, 0, 12), ll=(-20, 0, -12),
             torso=(-18, 20, 0), head=(22, 0, 0), body_rot=(-40, 0, 0), body_y=1.5)
LAND = Pose(ra=(-70, 0, 40), la=(-35, 0, -55), rl=(-40, 0, 15), ll=(35, 0, -15),
            torso=(16, 30, 0), head=(15, -18, 0))

RECOIL = Clip("flame_charge_recoil_release", 1.0, [
    (0.0, CROUCH, ease("easeOutExpo", **ARMS_BACK)),
    (0.1, BLAST, "easeOutCirc"),
    (0.35, BLAST.but(ra=(-70, 0, 25), la=(-65, 0, -25), rl=(-42, 0, 12), ll=(-25, 0, -12),
                     torso=(-14, -20, 0), head=(18, 15, 0), body_rot=(-28, 0, 0), body_y=1.0), "easeInCubic"),
    (0.55, LAND, ease("easeOutCubic", **ARMS_BACK)),
    (0.75, SETTLE, "easeInOutSine"),
    (1.0, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, RECOIL],
           "airborne_ok": {"flame_charge_release", "flame_charge_recoil_release"}}]
