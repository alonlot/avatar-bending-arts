"""Lightning (ability 13): the signature move. Northern Shaolin read: a slow circular breath that
gathers tension (both arms circle out, overhead and down across the body), the Iroh charge hold
(FA-8: lead arm at shoulder height, other hand low, wide stance), then an explosive side lunge with
the lead arm POINTING down the bolt's line and a recoil that kicks the arm up. Redirection holds the
crossed-forearm guard (FA-9) for the whole stance while the stance deepens and the torso guides."""
from rig import Clip, Pose, NEUTRAL

# The charge hold every clip of this chain passes through (FA-8).
HOLD = Pose(ra=(-90, 0, 8), la=(20, 0, -10), rl=(0, 0, 24), ll=(0, 0, -24), torso=(8, 0, 0), head=(10, 0, 0))

WINDUP = Clip("lightning_windup", 1.5, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # inhale: arms open out to the sides, step wide, chin lifts
    (0.3, Pose(ra=(-15, 0, 75), la=(-15, 0, -75), rl=(0, 0, 16), ll=(0, 0, -16),
               torso=(-6, -15, 0), head=(-20, 12, 0)), "easeInOutCubic"),
    # the circle rises overhead, chest open
    (0.65, Pose(ra=(-170, 0, 25), la=(-170, 0, -25), rl=(0, 0, 18), ll=(0, 0, -18),
                torso=(-12, 0, 0), head=(-28, 0, 0)), "easeInOutSine"),
    # exhale: arms come down crossing in front of the body, sink deeper, twist
    (1.05, Pose(ra=(-55, 0, -30), la=(-40, 0, 30), rl=(0, 0, 28), ll=(0, 0, -28),
                torso=(18, -30, 0), head=(22, -15, 0)), {"*": "easeOutBack", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    # the lead arm sweeps out to the front and points
    (1.3, Pose(ra=(-96, 0, 12), la=(26, 0, -14), rl=(0, 0, 25), ll=(0, 0, -25),
               torso=(8, 8, 0), head=(12, 8, 0)), "easeInOutSine"),
    (1.5, HOLD, None),
])

LOOP = Clip("lightning_charge_loop", 2.0, [
    (0.0, HOLD, "easeInOutSine"),
    (0.5, HOLD.but(ra=(-94, 0, 16), la=(26, 0, -14), rl=(0, 0, 28), ll=(0, 0, -28),
                   torso=(10, 8, 0), head=(14, -10, 4)), "easeInOutSine"),
    (1.0, HOLD.but(ra=(-86, 0, 2), torso=(6, -8, 0), head=(8, 10, -4)), "easeInOutSine"),
    (1.5, HOLD.but(ra=(-94, 0, 14), la=(14, 0, -6), rl=(0, 0, 27), ll=(0, 0, -27),
                   torso=(10, 5, 0), head=(14, -6, 2)), "easeInOutSine"),
    (2.0, HOLD, None),
], loop=True)

# The point: deep side lunge, lead arm straight down the bolt's line, rear arm flung back for the
# line, torso turned into it. Reached in 2 ticks out of the cock (explosive).
POINT = Pose(ra=(-95, 0, 0), la=(45, 0, -55), rl=(-30, 0, 30), ll=(25, 0, -28),
             torso=(15, -45, 0), head=(18, 0, 0))
RECOIL = POINT.but(ra=(-125, 0, 4), la=(50, 0, -60), torso=(4, -50, 0), head=(-18, 6, 0))

# The gathering cock (0.3 s, the anticipation): the lead arm is whipped up over the head as the energy
# is separated, the rear arm flung down and back, the torso wound the other way, the weight sunk onto
# the rear leg and the head turned onto the target. Then the explosive point.
COCK = Pose(ra=(-150, 0, 18), la=(30, 0, -42), rl=(-24, 0, 36), ll=(34, 0, -36),
            torso=(8, 32, 0), head=(10, -14, 0))

RELEASE = Clip("lightning_release", 1.6, [
    (0.0, HOLD, {"*": "easeOutCubic", "head": "easeInOutSine"}),
    # anticipation: cock back and up (sharp and linear into the pose), weight sinking to the rear leg
    (0.3, COCK, {"*": "easeInQuad", "torso": "easeOutExpo", "head": "easeOutExpo"}),
    # the strike (STRIKE_SECONDS = 0.4 s, 2 ticks later): the arm chops down to point, the bolt leaves
    (0.4, POINT, {"*": "easeOutElastic", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    (0.6, RECOIL, "easeInOutSine"),
    (1.0, RECOIL.but(ra=(-100, 0, 2), la=(38, 0, -45), torso=(10, -38, 0), head=(6, 4, 0)), "easeInOutCubic"),
    (1.6, NEUTRAL, None),
])

GUARD = Pose(ra=(-100, -30, 0), la=(-100, 30, 0), rl=(0, 0, 26), ll=(0, 0, -26), torso=(10, 0, 0), head=(18, 0, 0))
REDIRECT = Clip("lightning_redirect_release", 2.5, [
    (0.0, HOLD, "easeOutExpo"),
    (0.2, GUARD, "easeInOutSine"),
    # in through one arm, down through the stomach: the stance sinks and the torso turns to guide
    (0.8, GUARD.but(rl=(0, 0, 32), ll=(0, 0, -32), torso=(16, 30, 0), head=(14, -18, 0)), "easeInOutSine"),
    # ...and out the other: the torso turns back the other way
    (1.5, GUARD.but(rl=(0, 0, 32), ll=(0, 0, -32), torso=(16, -30, 0), head=(14, 18, 0)), "easeInOutSine"),
    (2.2, GUARD, "easeOutCubic"),
    (2.5, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, REDIRECT], "signature": True}]
