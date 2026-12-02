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
    climb lasts WALL_RUN_TICKS (1.2 s), then the vault over the top tucks and lands.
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
# The airborne flight pose (Azula over the Boiling Rock): whole body leaning into travel, both
# fists driven back and down along the body as thrusters, legs trailing TOGETHER, head up toward
# travel. The release reaches it, sways once, and is back on it at FLIGHT_HANDOFF; from there the
# client chains the looping FLIGHT_HOLD for as long as the caster stays airborne
# (client/anim PlayerAnimDriver + primitive AirborneHoldTracker), then FLIGHT_LAND on touchdown.
FLY = Pose(ra=(28, 0, 12), la=(28, 0, -12), rl=(14, 0, 2), ll=(14, 0, -2), torso=(4, -12, 0),
           head=(-45, 0, 0), body_rot=(60, 0, 0), body_y=0.0)
# The gentle thruster sway: the body banks, the torso counter-twists, one fist pushes harder.
SWAY_L = FLY.but(ra=(34, 0, 14), la=(24, 0, -10), rl=(17, 0, 2), ll=(13, 0, -2), torso=(4, 12, 0),
                 head=(-42, -12, 0), body_rot=(62, 0, 8))
SWAY_R = SWAY_L.mirror()
FLIGHT_LENGTH = 2.0  # JetPropulsionMath.FLIGHT_MAX_TICKS / 20
FLIGHT_HANDOFF = 1.4  # JetPropulsion.FLIGHT_HOLD_HANDOFF_TICKS / 20: the release is on FLY here

RELEASE = Clip("jet_propulsion_release", FLIGHT_LENGTH, [
    (0.0, STANCE, {"*": "easeOutExpo", "head": "easeOutCirc"}),
    (0.15, SPRING, {"*": "easeOutCubic", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.45, FLY, "easeInOutSine"),
    (0.9, SWAY_L, "easeInOutSine"),
    (FLIGHT_HANDOFF, FLY, "easeInOutCubic"),
    # recovery (only seen when the caster has already landed by the hand-off)
    (1.75, Pose(ra=(14, 0, 8), la=(14, 0, -8), rl=(-12, 0, 5), ll=(10, 0, -5), torso=(4, -8, 0),
                head=(-10, 0, 0), body_rot=(10, 0, 0), body_y=0.0), "easeInOutSine"),
    (2.0, NEUTRAL, None),
])

# Held, looping, while the caster is still in the air after the release's flight beat.
FLIGHT_HOLD = Clip("jet_propulsion_flight_hold", 1.6, [
    (0.0, FLY, "easeInOutSine"),
    (0.4, SWAY_L, "easeInOutSine"),
    (1.2, SWAY_R, "easeInOutSine"),
    (1.6, FLY, None),
], loop=True)

# Touchdown: the body swings upright into a low landing stance in 3 ticks, then rises to neutral.
LAND_CROUCH = Pose(ra=(38, 0, 16), la=(38, 0, -16), ll=(-36, 0, -14), rl=(30, 0, 14),
                   torso=(16, -24, 0), head=(12, 8, 0))
FLIGHT_LAND = Clip("jet_propulsion_flight_land", 0.8, [
    (0.0, FLY, {"*": "easeOutCubic", "head": "easeOutCirc"}),
    (0.15, LAND_CROUCH, {"*": "easeInOutSine", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.45, Pose(ra=(14, 0, 8), la=(14, 0, -8), ll=(-14, 0, -6), rl=(12, 0, 6), torso=(6, -8, 0),
                head=(3, 2, 0)), "easeInOutSine"),
    (0.8, NEUTRAL, None),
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
# The bursts stop at AIR_WALK_STEPS: the walker glides on the slow-fall tail. The release sits
# exactly on AIR_GLIDE there (JetPropulsion.AIR_WALK_HOLD_HANDOFF_TICKS); while the caster is still
# airborne the client loops AIR_WALK_HOLD (a slow treading float on that pose) and plays
# AIR_WALK_LAND on touchdown. Already down: the release's own recovery plays.
AIR_GLIDE = STEP_A.but(rl=(20, 0, 3), ll=(4, 0, -3), body_rot=(22, 0, 0))
AIR_WALK = Clip("jet_propulsion_air_walk_release", 2.4, [
    (0.0, STANCE, {"*": "easeOutExpo", "head": "easeOutCirc"}),
    *steps,
    (AIR_WALK_STEPS, AIR_GLIDE, "easeInOutSine"),
    (2.4, NEUTRAL, None),
])

# The float: slow treading steps on the air (no bursts left), the torso swaying with them.
AIR_GLIDE_B = AIR_GLIDE.mirror()
AIR_WALK_HOLD = Clip("jet_propulsion_air_walk_hold", 1.2, [
    (0.0, AIR_GLIDE, "easeInOutSine"),
    (0.6, AIR_GLIDE_B, "easeInOutSine"),
    (1.2, AIR_GLIDE, None),
], loop=True)

# Touchdown from the float: upright into a low landing stance in 3 ticks, then up to neutral.
AIR_WALK_LAND = Clip("jet_propulsion_air_walk_land", 0.8, [
    (0.0, AIR_GLIDE, {"*": "easeOutCubic", "head": "easeOutCirc"}),
    (0.15, LAND_CROUCH, {"*": "easeInOutSine", "right_arm": "easeOutBack", "left_arm": "easeOutBack"}),
    (0.45, Pose(ra=(14, 0, 8), la=(14, 0, -8), ll=(-14, 0, -6), rl=(12, 0, 6), torso=(6, -8, 0),
                head=(3, 2, 0)), "easeInOutSine"),
    (0.8, NEUTRAL, None),
])

# ------------------------------------------------------------------ shift: wall run (FA-6)
def stride(right_up):
    up, down = (-58, 0, 3), (32, 0, 3)
    return Pose(ra=(-172, 0, 6), la=(-172, 0, -6),
                rl=up if right_up else down, ll=(down[0], 0, -3) if right_up else (up[0], 0, -3),
                torso=(-4, 25 if right_up else -25, 0), head=(-30, -12 if right_up else 12, 0), body_y=0.0)


CLIMB = 1.2  # JetPropulsionMath.WALL_RUN_TICKS / 20 (a 5-block wall ends the run at about 1.0 s)
WALL_RUN = Clip("jet_propulsion_wall_run_release", 1.8, [
    (0.0, STANCE, {"*": "easeOutExpo", "head": "easeOutCirc"}),
    (0.1, stride(True), "easeInOutSine"),
    (0.3, stride(False), "easeInOutSine"),
    (0.5, stride(True), "easeInOutSine"),
    (0.7, stride(False), "easeInOutSine"),
    (0.9, stride(True), "easeInOutSine"),
    (1.05, stride(False), "easeOutCirc"),
    # the climb ends: the vault over the top, knees tucked forward, arms sweeping forward
    (CLIMB, Pose(ra=(-130, 0, 10), la=(-130, 0, -10), rl=(-55, 0, 5), ll=(-48, 0, -5), torso=(16, 20, 0),
                 head=(-15, 0, 0), body_rot=(20, 0, 0), body_y=1.0), "easeInOutCubic"),
    (1.5, Pose(ra=(-40, 0, 14), la=(-40, 0, -14), rl=(-12, 0, 6), ll=(10, 0, -6), torso=(10, 3, 0),
               head=(4, 0, 0), body_rot=(6, 0, 0), body_y=0.0), "easeInOutSine"),
    (1.8, NEUTRAL, None),
])

CHAINS = [{
    "windup": WINDUP, "loop": LOOP, "releases": [RELEASE, AIR_WALK, WALL_RUN], "signature": True,
    "airborne_ok": {"jet_propulsion_release", "jet_propulsion_air_walk_release", "jet_propulsion_wall_run_release"},
}, {
    # The airborne hold and its landing, chained by the client (not an AnimationClipSet slot). Listed
    # as a chain so the generator checks the loop closure, the hold -> land seam and the land's
    # neutral end; the release(@FLIGHT_HANDOFF) -> hold seam is pinned by MovementClipTest.
    "windup": FLIGHT_HOLD, "windup_loops": True, "loop": None, "releases": [FLIGHT_LAND], "signature": False,
    "airborne_ok": {"jet_propulsion_flight_hold", "jet_propulsion_flight_land"},
}, {
    # The air walk's airborne hold and landing, likewise (release@AIR_WALK_STEPS -> hold seam: MovementClipTest).
    "windup": AIR_WALK_HOLD, "windup_loops": True, "loop": None, "releases": [AIR_WALK_LAND], "signature": False,
    "airborne_ok": {"jet_propulsion_air_walk_hold", "jet_propulsion_air_walk_land"},
}]
