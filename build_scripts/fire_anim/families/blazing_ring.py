"""Blazing Ring (ability 5): the low spin kick, a signature move. Northern Shaolin read: the windup
steps wide, counter-twists, then drops into a crouch stance (pu bu: sitting on the left leg, the
right leg stretched out to the side) with the torso coiled right-shoulder-back and the left hand
reaching for the floor (FA-11 "spinning on one hand and foot"). The release first chambers (crouch, the sweeping leg tucked, torso wound, head leading, 0.3 s), then snaps the sweeping leg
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

# The chamber (0.3 s, the anticipation): the body sinks onto the left leg, the sweeping (right) leg is
# drawn up and tucked, the torso winds further right-shoulder-back, the arms cock wide and the head
# turns to lead (it looks where the kick will go before the body follows). The body bone itself stays
# square: the spin only ever turns one way.
CHAMBER = Pose(ra=(55, 0, 88), la=(-68, 0, -28), rl=(-78, 0, 26), ll=(-62, 0, -14),
               torso=(26, 62, 0), head=(14, -36, 0))

RELEASE = Clip("blazing_ring_release", 1.7, [
    (0.0, COIL.but(body_rot=(0, 0, 0)), ease("easeOutCubic", torso="easeOutExpo", head="easeOutExpo")),
    # anticipation: crouch, chamber the leg, wind the torso, head leads (0.3 s)
    (0.3, CHAMBER, ease("easeInQuad", right_leg="easeOutExpo", torso="easeOutExpo", head="easeOutExpo",
                        body="easeInQuad", **ARMS_BACK)),
    # the strike (STRIKE_SECONDS = 0.45 s): the leg snaps fully out and the spin is well under way
    (0.45, SWEEP.but(body_rot=(0, -140, 0)), ease("easeInOutSine", body="easeOutQuad")),
    # a full turn, held at 360 by a 'step' key (360 == 0 on screen) so it never unwinds
    (0.9, SWEEP_END.but(body_rot=(0, -360, 0)), ease("linear", body="step")),
    (0.95, SWEEP_END, ease("easeInOutCubic", **ARMS_BACK)),
    (1.25, GUARD, "easeInOutSine"),
    (1.7, NEUTRAL, None),
])

# FA-10: low bow-stance lunge, right palm raised overhead, left arm level out to its side; the torso
# turned hard toward the level arm, the eyes on the left hand.
CIRCLE = Pose(ra=(-175, 0, 10), la=(0, 0, -90), rl=(-42, 0, 15), ll=(38, 0, -15),
              torso=(14, 40, 0), head=(-18, -22, 0))
SUN_RELEASE = Clip("blazing_ring_sun_warrior_release", 1.1, [
    (0.0, COIL, ease("easeOutExpo", **ARMS_BACK)),
    # the sharp circular sweep: the lead arm whips round in a wide arc while the other opens out (0.3 s windup)
    (0.15, CIRCLE.but(ra=(-95, 0, 62), la=(-22, 0, -62), rl=(-34, 0, 20), ll=(30, 0, -14),
                      torso=(20, 18, 0), head=(-8, -6, 0)), "easeInOutSine"),
    (0.3, CIRCLE, "easeOutCubic"),
    # the circle hangs: the stance sinks a touch deeper, the palms press outward
    (0.6, CIRCLE.but(ra=(-168, 0, 18), la=(-4, 0, -86), rl=(-45, 0, 15), ll=(40, 0, -15),
                     torso=(16, 34, 0), head=(-12, -16, 0)), "easeInOutCubic"),
    (1.1, NEUTRAL, None),
])

# The camp ring (the full hold, BlazingRing's CAMP_RELEASE_CLIP): the player rises out of the coil into a calm, upright
# standing stance (feet shoulder-width, no spin) and breathes while the ring stands: the arms lift and the chin rises
# on each inhale, the arms sink and the head bows on each exhale. The ring appears on 0.45 s (the strike beat, the
# start of its first exhale) and breathes with a 1.8 s period (0.8 s exhale, 1.0 s inhale: BlazingRingCampMath), 7 s
# in all; the clip is that long and ends neutral.
IN = Pose(ra=(-78, 0, 40), la=(-78, 0, -40), rl=(0, 0, 9), ll=(0, 0, -9), torso=(-5, 12, 0), head=(-14, 0, 0))
OUT = Pose(ra=(-18, 0, 36), la=(-18, 0, -36), rl=(0, 0, 9), ll=(0, 0, -9), torso=(8, -12, 0), head=(16, 0, 0))
BREATHE = "easeInOutSine"
CAMP = Clip("blazing_ring_camp_release", 7.45, [
    (0.0, COIL.but(body_rot=(0, 0, 0)), ease("easeOutCubic", torso="easeOutCubic", head="easeOutCubic")),
    (0.45, IN, ease(BREATHE)),
    (1.25, OUT, ease(BREATHE)),
    (2.25, IN, ease(BREATHE)),
    (3.05, OUT, ease(BREATHE)),
    (4.05, IN, ease(BREATHE)),
    (4.85, OUT, ease(BREATHE)),
    (5.85, IN, ease(BREATHE)),
    (6.65, OUT, ease(BREATHE)),
    (7.45, NEUTRAL, None),
])

CHAINS = [{"windup": WINDUP, "loop": None, "releases": [RELEASE, SUN_RELEASE], "followups": [CAMP], "signature": True}]
