"""Lightning (ability 13): the signature move. Northern Shaolin read: a slow circular breath that
gathers tension (both arms circle out, overhead and down across the body), the Iroh charge hold
(FA-8: lead arm at shoulder height, other hand low, wide stance), then an explosive side lunge with
the lead arm POINTING down the bolt's line and a recoil that kicks the arm up. Redirection holds the
crossed-forearm guard (FA-9) for the whole stance while the stance deepens and the torso guides."""
from rig import Clip, Pose, NEUTRAL

# The charge hold every clip of this chain passes through (FA-8).
HOLD = Pose(ra=(-90, 0, 8), la=(20, 0, -8), rl=(0, 0, 16), ll=(0, 0, -16), torso=(4, 0, 0), head=(5, 0, 0))

WINDUP = Clip("lightning_windup", 1.5, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # inhale: arms open out to the sides, step wide, chin lifts
    (0.3, Pose(ra=(-15, 0, 70), la=(-15, 0, -70), rl=(0, 0, 12), ll=(0, 0, -12),
               torso=(-4, -10, 0), head=(-8, 6, 0)), "easeInOutCubic"),
    # the circle rises overhead, chest open
    (0.65, Pose(ra=(-165, 0, 25), la=(-165, 0, -25), rl=(0, 0, 14), ll=(0, 0, -14),
                torso=(-8, 0, 0), head=(-15, 0, 0)), "easeInOutSine"),
    # exhale: arms come down crossing in front of the body, sink deeper, twist
    (1.05, Pose(ra=(-55, 0, -25), la=(-40, 0, 25), rl=(0, 0, 19), ll=(0, 0, -19),
                torso=(10, -15, 0), head=(10, -8, 0)), {"*": "easeOutBack", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    # the lead arm sweeps out to the front and points
    (1.3, Pose(ra=(-96, 0, 12), la=(26, 0, -12), rl=(0, 0, 17), ll=(0, 0, -17),
               torso=(4, 4, 0), head=(4, 4, 0)), "easeInOutSine"),
    (1.5, HOLD, None),
])

LOOP = Clip("lightning_charge_loop", 2.0, [
    (0.0, HOLD, "easeInOutSine"),
    (0.5, HOLD.but(ra=(-93, 0, 14), la=(24, 0, -12), rl=(0, 0, 19), ll=(0, 0, -19),
                   torso=(5, 5, 0), head=(6, -4, 2)), "easeInOutSine"),
    (1.0, HOLD.but(ra=(-87, 0, 4), torso=(3, -4, 0), head=(4, 4, -2)), "easeInOutSine"),
    (1.5, HOLD.but(ra=(-93, 0, 12), la=(16, 0, -6), rl=(0, 0, 18), ll=(0, 0, -18),
                   torso=(5, 3, 0), head=(6, -2, 1)), "easeInOutSine"),
    (2.0, HOLD, None),
], loop=True)

# The point: deep side lunge, lead arm straight down the bolt's line, rear arm flung back for the
# line, torso turned into it. Reached in 3 ticks (explosive).
POINT = Pose(ra=(-95, 0, 0), la=(40, 0, -50), rl=(0, 0, 32), ll=(0, 0, -32),
             torso=(8, -25, 0), head=(2, 10, 0))
RECOIL = POINT.but(ra=(-118, 0, 4), la=(46, 0, -55), torso=(2, -30, 0), head=(-6, 10, 0))

RELEASE = Clip("lightning_release", 1.2, [
    (0.0, HOLD, "easeOutExpo"),
    (0.15, POINT, {"*": "easeOutElastic", "torso": "easeOutCubic", "head": "easeOutCubic"}),
    (0.35, RECOIL, "easeInOutSine"),
    (0.8, RECOIL.but(ra=(-100, 0, 2), la=(36, 0, -40), torso=(6, -22, 0), head=(2, 6, 0)), "easeInOutCubic"),
    (1.2, NEUTRAL, None),
])

GUARD = Pose(ra=(-100, -30, 0), la=(-100, 30, 0), rl=(0, 0, 22), ll=(0, 0, -22), torso=(6, 0, 0), head=(10, 0, 0))
REDIRECT = Clip("lightning_redirect_release", 2.5, [
    (0.0, HOLD, "easeOutExpo"),
    (0.2, GUARD, "easeInOutSine"),
    # in through one arm, down through the stomach: the stance sinks and the torso turns to guide
    (0.8, GUARD.but(rl=(0, 0, 26), ll=(0, 0, -26), torso=(10, 14, 0), head=(8, -8, 0)), "easeInOutSine"),
    # ...and out the other: the torso turns back the other way
    (1.5, GUARD.but(rl=(0, 0, 26), ll=(0, 0, -26), torso=(10, -14, 0), head=(8, 8, 0)), "easeInOutSine"),
    (2.2, GUARD, "easeOutCubic"),
    (2.5, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": LOOP, "releases": [RELEASE, REDIRECT], "signature": True}]
