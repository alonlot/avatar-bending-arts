"""Flame Charge (ability 10): deep launch crouch, arms flung back, body arrow-straight. Northern
Shaolin read: the windup swings the arms FORWARD first (the counter-move that loads them), then
whips them back as the body drops into a deep, long bow stance, torso low, chin up on the target.
The release (strike 0: the dash starts at the cast) pitches the whole body bone forward into an
arrow with the arms trailing; it stays an arrow for the server's dash (FlameChargeMath.DASH_TICKS
= 8 ticks = 0.4 s), then brakes into a low skid and recovers. The recoil blasts both palms forward
and low (FA-14) and is hurled backward, tipping back, then lands in a crouch.

Sign notes: JSON body X + = whole body leaning FORWARD (the loader negates it)."""
from rig import Clip, Pose, NEUTRAL

# Windup end == every release start: the launch crouch.
CROUCH = Pose(ra=(80, 0, 16), la=(78, 0, -16), rl=(-52, 0, 6), ll=(48, 0, -6),
              torso=(34, -10, 0), head=(-14, 5, 0))

WINDUP = Clip("flame_charge_windup", 0.6, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # load: the arms swing forward, the weight rocks back, chin up to sight the target
    (0.25, Pose(ra=(-70, 0, 10), la=(-60, 0, -10), rl=(-20, 0, 5), ll=(15, 0, -5),
                torso=(-4, 10, 0), head=(-5, 0, 0)), {"*": "easeOutCirc", "torso": "easeInOutCubic"}),
    # the arms whip back and the body drops into the long, deep stance
    (0.45, CROUCH.but(ra=(72, 0, 14), la=(70, 0, -14), torso=(30, -8, 0), head=(-12, 4, 0)), "easeInOutSine"),
    (0.6, CROUCH, None),
])

DASH_END = 0.4  # FlameChargeMath.DASH_TICKS (8) / 20: the arrow lasts exactly as long as the dash

ARROW = Pose(ra=(40, 0, 10), la=(40, 0, -10), rl=(8, 0, 2), ll=(14, 0, -2),
             torso=(0, -6, 0), head=(-16, 0, 0), body_rot=(68, 0, 0), body_y=1.0)
SKID = Pose(ra=(-60, 0, 30), la=(-30, 0, -40), rl=(-45, 0, 10), ll=(35, 0, -12),
            torso=(-6, 20, 0), head=(6, -6, 0))
SETTLE = Pose(ra=(-30, 0, 15), la=(-20, 0, -15), rl=(-25, 0, 8), ll=(20, 0, -8),
              torso=(4, 8, 0), head=(2, 4, 0))

RELEASE = Clip("flame_charge_release", 1.0, [
    (0.0, CROUCH, "easeOutExpo"),
    (0.1, ARROW, "easeInOutSine"),
    # mid-dash: the legs flutter, the torso trims the line
    (0.25, ARROW.but(ra=(48, 0, 12), la=(45, 0, -12), rl=(4, 0, 2), ll=(18, 0, -2),
                     torso=(0, 6, 0), head=(-14, 4, 0), body_rot=(70, 0, 0)), "easeInOutSine"),
    (DASH_END, ARROW.but(body_rot=(60, 0, 0), body_y=0.5, head=(-12, -2, 0)),
     {"*": "easeOutCirc", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.55, SKID, "easeInOutSine"),
    (0.75, SETTLE, "easeInOutSine"),
    (1.0, NEUTRAL, None),
])

# FA-14: both palms pressed forward and low, the blast hurls the body back.
BLAST = Pose(ra=(-55, 0, 20), la=(-55, 0, -20), rl=(-30, 0, 8), ll=(-15, 0, -8),
             torso=(-12, 8, 0), head=(12, 0, 0), body_rot=(-35, 0, 0), body_y=1.5)
LAND = Pose(ra=(-45, 0, 35), la=(-30, 0, -45), rl=(-40, 0, 12), ll=(30, 0, -12),
            torso=(14, 12, 0), head=(6, -6, 0))

RECOIL = Clip("flame_charge_recoil_release", 1.0, [
    (0.0, CROUCH, {"*": "easeOutExpo"}),
    (0.1, BLAST, "easeOutCirc"),
    (0.35, BLAST.but(ra=(-65, 0, 25), la=(-60, 0, -25), rl=(-35, 0, 10), ll=(-20, 0, -10),
                     torso=(-10, -6, 0), head=(10, 4, 0), body_rot=(-25, 0, 0), body_y=1.0), "easeInCubic"),
    (0.55, LAND, {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.75, SETTLE, "easeInOutSine"),
    (1.0, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, RECOIL],
           "airborne_ok": {"flame_charge_release", "flame_charge_recoil_release"}}]
