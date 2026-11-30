"""Jet Propulsion (ability 12): the signature flight. Spec row 12: "arms and legs angled back, body
leaning into travel. Azula over the Boiling Rock lake." Pose reference FA-6 (Jeong Jeong: body
vertical, arms straight overhead, legs together trailing down) is the VERTICAL rise: it is used for
the wall run (running up a surface), not for the steered flight.

Northern Shaolin read: a long, low gathering of the jets (arms swing up, then sweep down and back
while the caster drops into a deep launch stance, lead foot forward, rear leg back, torso pitched and
twisted), a charge loop that breathes on that stance, then each release explodes off the ground in
2-3 ticks:
  * release (L, flight): the take-off spring, then Azula's flight posture: the whole body pitched
    into travel (body bone), arms and legs angled back, a slow banking sway; long recovery.
    Length = JetPropulsionMath.FLIGHT_MAX_TICKS (the longest flight).
  * air walk (R): flame-burst steps. A jet step bursts every STEP_PERIOD ticks (0.3 s); each step
    key lands 2 ticks after its burst, legs trading which one drives back; body leaning into
    travel, arms angled back. The steps last AIR_WALK_TICKS (2 s), then the recovery.
  * wall run (shift): FA-6, arms straight overhead, body vertical, legs pumping up the wall; the
    climb lasts WALL_RUN_TICKS (0.8 s), then the vault over the top tucks and lands.
strikeSeconds is 0 for all three (JetPropulsion.register): the jets start at cast time.
"""
from rig import Clip, Pose, NEUTRAL

# The deep launch stance: left foot forward, right leg far back, torso pitched and twisted, arms
# swept down and back (the jets gathering at the hands), chin up to keep the eyes on the line.
# (Large on purpose: in-game recordings showed box-renderer magnitudes read as mild.)
STANCE = Pose(ra=(45, 0, 18), la=(45, 0, -18), ll=(-42, 0, -15), rl=(36, 0, 15),
              torso=(18, -38, 0), head=(-20, 16, 0))

WINDUP = Clip("jet_propulsion_windup", 0.8, [
    (0.0, NEUTRAL, "easeInOutSine"),
    # anticipation: rise onto the breath, arms swing forward and up, the feet set
    (0.3, Pose(ra=(-60, 0, 10), la=(-60, 0, -10), ll=(-12, 0, -6), rl=(10, 0, 6),
               torso=(-8, 20, 0), head=(-18, -15, 0)), {"*": "easeInOutCubic", "head": "easeInOutSine"}),
    # ...then the arms sweep down and back as the stance drops deep
    (0.6, STANCE.but(ra=(55, 0, 20), la=(55, 0, -20), torso=(20, -42, 0), head=(-22, 18, 0)),
     {"*": "easeOutCirc", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.8, STANCE, None),
])

LOOP = Clip("jet_propulsion_charge_loop", 1.2, [
    (0.0, STANCE, "easeInOutSine"),
    # the jets build: the stance sinks, the arms press further back, the torso coils a little more
    (0.6, STANCE.but(ra=(55, 0, 22), la=(55, 0, -22), ll=(-45, 0, -15), rl=(39, 0, 15),
                     torso=(22, -44, 0), head=(-24, 8, 0)), "easeInOutSine"),
    (1.2, STANCE, None),
], loop=True)

# ------------------------------------------------------------------ L: flight (Azula)
# The take-off spring: legs snap straight and together, arms flung down and back, body lifting.
SPRING = Pose(ra=(55, 0, 12), la=(55, 0, -12), rl=(6, 0, 2), ll=(-4, 0, -2), torso=(10, -20, 0),
              head=(-20, 0, 0), body_rot=(15, 0, 0), body_y=1.5)
# Azula's flight posture: whole body pitched into travel, arms and legs angled back.
FLY = Pose(ra=(45, 0, 15), la=(45, 0, -15), rl=(24, 0, 5), ll=(40, 0, -5), torso=(4, -20, 0),
           head=(-45, 10, 0), body_rot=(60, 0, 0), body_y=0.0)
FLIGHT_LENGTH = 2.0  # JetPropulsionMath.FLIGHT_MAX_TICKS / 20

RELEASE = Clip("jet_propulsion_release", FLIGHT_LENGTH, [
    (0.0, STANCE, {"*": "easeOutExpo", "head": "easeOutCirc"}),
    (0.15, SPRING, {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.45, FLY, "easeInOutSine"),
    # banking sway: legs trade, the body rolls into the turn, the torso counter-twists
    (0.9, FLY.but(rl=(42, 0, 5), ll=(22, 0, -5), torso=(4, 22, 0), head=(-42, -18, 0), body_rot=(62, 0, 14)),
     "easeInOutSine"),
    (1.4, FLY.but(ra=(50, 0, 18), la=(50, 0, -18), torso=(4, -22, 0), head=(-45, 18, 0), body_rot=(57, 0, -14)),
     {"*": "easeInOutCubic", "right_arm": "easeOutElastic", "left_arm": "easeOutElastic"}),
    # recovery: the body swings upright, legs come under, arms lower
    (1.75, Pose(ra=(14, 0, 8), la=(14, 0, -8), rl=(-12, 0, 5), ll=(10, 0, -5), torso=(4, -8, 0),
                head=(-10, 0, 0), body_rot=(10, 0, 0), body_y=0.0), "easeInOutSine"),
    (2.0, NEUTRAL, None),
])

# ------------------------------------------------------------------ R: air walk (jet-stepping)
STEP_A = Pose(ra=(40, 0, 18), la=(34, 0, -14), rl=(50, 0, 6), ll=(-35, 0, -6), torso=(6, -28, 0),
              head=(-35, -15, 0), body_rot=(40, 0, 0), body_y=0.0)
STEP_B = STEP_A.mirror()
STEP_EASE = {"*": "easeInOutSine", "right_leg": "easeOutExpo", "left_leg": "easeOutExpo"}
AIR_WALK_STEPS = 2.0  # JetPropulsionMath.AIR_WALK_TICKS / 20

steps = []
t, a = 0.1, True
while t < AIR_WALK_STEPS - 1e-9:
    steps.append((round(t, 2), STEP_A if a else STEP_B, STEP_EASE))
    t, a = t + 0.3, not a
AIR_WALK = Clip("jet_propulsion_air_walk_release", 2.4, [
    (0.0, STANCE, {"*": "easeOutExpo", "head": "easeOutCirc"}),
    *steps,
    # the bursts stop at 2.0 s: glide one beat, then the recovery
    (AIR_WALK_STEPS, STEP_A.but(rl=(20, 0, 3), ll=(4, 0, -3), body_rot=(22, 0, 0)), "easeInOutSine"),
    (2.4, NEUTRAL, None),
])

# ------------------------------------------------------------------ shift: wall run (FA-6)
def stride(right_up):
    up, down = (-58, 0, 3), (32, 0, 3)
    return Pose(ra=(-172, 0, 6), la=(-172, 0, -6),
                rl=up if right_up else down, ll=(down[0], 0, -3) if right_up else (up[0], 0, -3),
                torso=(-4, 25 if right_up else -25, 0), head=(-30, -12 if right_up else 12, 0), body_y=0.0)


CLIMB = 0.8  # JetPropulsionMath.WALL_RUN_TICKS / 20
WALL_RUN = Clip("jet_propulsion_wall_run_release", 1.4, [
    (0.0, STANCE, {"*": "easeOutExpo", "head": "easeOutCirc"}),
    (0.1, stride(True), "easeInOutSine"),
    (0.3, stride(False), "easeInOutSine"),
    (0.5, stride(True), "easeInOutSine"),
    (0.7, stride(False), "easeOutCirc"),
    # the climb ends: the vault over the top, knees tucked forward, arms sweeping forward
    (CLIMB, Pose(ra=(-130, 0, 10), la=(-130, 0, -10), rl=(-55, 0, 5), ll=(-48, 0, -5), torso=(16, 20, 0),
                 head=(-15, 0, 0), body_rot=(20, 0, 0), body_y=1.0), "easeInOutCubic"),
    (1.1, Pose(ra=(-40, 0, 14), la=(-40, 0, -14), rl=(-12, 0, 6), ll=(10, 0, -6), torso=(10, 3, 0),
               head=(4, 0, 0), body_rot=(6, 0, 0), body_y=0.0), "easeInOutSine"),
    (1.4, NEUTRAL, None),
])

CHAINS = [{
    "windup": WINDUP, "loop": LOOP, "releases": [RELEASE, AIR_WALK, WALL_RUN], "signature": True,
    "airborne_ok": {"jet_propulsion_release", "jet_propulsion_air_walk_release", "jet_propulsion_wall_run_release"},
}]
