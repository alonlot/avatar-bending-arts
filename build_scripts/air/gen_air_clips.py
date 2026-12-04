#!/usr/bin/env python3
"""Plan 4B Task 8: every airbending playerAnimator clip (65 files; the glide pose is 4A's air_glider_glide).

    python3 build_scripts/air/gen_air_clips.py           # writes the JSON clips and AirClipStrikes.java
    python3 build_scripts/air/gen_air_clips.py --check   # solve and validate only, write nothing
    python3 build_scripts/air/air_preview.py [filter] --out DIR   # contact sheets of the written JSON

Style (LANE_RULES "Quality bar", air spec section 1, pose reference section 4): BAGUAZHANG. The feet never
settle: every clip keys the head, torso and both legs, and the legs walk the circle - mud-stepping (the foot
skims flat, weight low and level), kou bu (toe-in step) and bai bu (toe-out step), pivots on the balls of the
feet. The torso turns in toward the centre of the circle, the lead palm extended at eye height, the rear hand
under the lead elbow, the gaze over the lead hand. Palm changes coil the spine and swap the arms. Releases
are long: anticipation (gather, coil, inhale) -> strike -> follow-through (often a whole spin, Aang-light)
-> settle into the guard -> neutral. Air Blades is the one deliberate exception (spec 14: the cut is made by
STOPPING; the hips arrive a beat late), and Spiritual Projection's loop has no motion at all (spec 16).

Sources: pose reference ids AA-1..AA-13 and section 4.2 ([S] read off a still, [S~] estimate, [R] real
posture, [I] inferred); abilities with no still are keyed from the air spec's animation column. Breath of
Wind raises both arms on the inhale (AA-7, ruling R4B-BREATH-ARMS). Yangchen's suffocation has no canon pose
at all: [I].

Units and signs are build_scripts/anim_preview/water_rig.py's (its header has the evidence; the body bone was
re-checked against PlayerRendererMixin bytecode for this task: injected at the RETURN of setupRotations,
before the model flip, ZP/YP/XP after the loader negates body X and Y, so JSON body X + = lean forward and
JSON body Y + = turn right). This module adds three things on top of the rig:
  * toe-in / toe-out: rtoe / ltoe degrees (+ = toe OUT), written as the leg's yaw with the leg's pitch and
    roll re-solved so the foot stays where the rig put it;
  * gaze: the head given RELATIVE to where the torso faces (Bagua: the eyes follow the lead hand);
  * spin: whole-body yaw (+ = turn right), applied to the body bone only, after the pose is solved, so the
    feet turn with the body (a pivot on the balls of the feet). A full turn is written as ... -360 (step) ->
    0 one tick later: playerAnimator blends angles linearly (cross-fades, the return-to-default tail), so a
    clip must never END at +-360.

Clip contract (tested by AirClipJsonTest): lengths and loop flags equal AirClips.SECONDS / AirClips.LOOPING
(read from AirClips.java here too); a windup starts on neutral; a one-shot release ends on neutral; a loop
ends where it starts; every bone (head, torso, both arms, both legs, body) keyed from t = 0 to the end.
STRIKES below is written into the values of AirClips.STRIKES (the cast code's strike table; ruling R-AIR-STRIKE):
the generator's keyframes are the source of truth, each one-shot strike is a keyframe of the clip, and every
strike must be > 0 and <= AirClips.STRIKE_MAX_FRACTION of its clip.
"""
import json
import math
import os
import re
import sys
from dataclasses import dataclass, replace

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, os.path.join(ROOT, "build_scripts", "anim_preview"))
import water_rig as rig  # noqa: E402  (the shared pose solver; nothing in it is water-specific)

CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")
AIR_CLIPS_JAVA = os.path.join(ROOT, "src", "main", "java", "com", "avatarbending", "ability", "air", "AirClips.java")

SINK_LIMIT_PX = 2.7   # a planted foot drawn below the floor = the implied bent knee; more reads as wading
SOLE_LIMIT_PX = -2.0  # a lifted (swinging) foot may skim this far into the floor (mud-stepping, no knee)

# Group lead/lag in ticks (interior keys only). Bagua: the gaze and the waist lead, the feet follow, the palms
# arrive last - the spiral travels outward from the spine.
BAGUA = {"head": -2, "torso": -2, "base": -1, "arms": 0}
EVEN = {"head": 0, "torso": 0, "base": 0, "arms": 0}
LATE_HIPS = {"head": -1, "arms": 0, "torso": 1, "base": 2}   # Air Blades: the hips arrive a beat late


# ==========================================================================================================
# Pose
# ==========================================================================================================

def G(right, fwd):
    """A planted foot, px from the body centre in the body's own frame (right +, forward +)."""
    return ("g", float(right), float(fwd))


def D(pitch, out):
    """A lifted leg pointing (pitch: - = forward, + = back; out: + = away from the centre line), body frame."""
    return ("d", float(pitch), float(out))


@dataclass(frozen=True)
class A:
    ra: tuple = (0.0, 0.0, 0.0)      # right arm (pitch, swing, out): swing/out + = away from the centre line
    la: tuple = (0.0, 0.0, 0.0)
    tyaw: float = 0.0                # torso, + = turned to the right (left shoulder forward)
    tpitch: float = 0.0
    lean: float = 0.0                # whole body, + = forward
    roll: float = 0.0                # whole body, + = toward the player's LEFT
    hip: tuple = (0.0, 0.0)          # weight shift, px (right, forward)
    rf: tuple = G(rig.HIP_R, 0.0)
    lf: tuple = G(-rig.HIP_R, 0.0)
    rtoe: float = 0.0                # + = toe out (bai bu), - = toe in (kou bu)
    ltoe: float = 0.0
    sink: float = 0.0
    rise: float = 0.0
    gaze: tuple = (0.0, 0.0, 0.0)    # head (pitch down, yaw relative to the torso's facing, roll); pitch is world
    head_fwd: float = 0.0
    shrug: float = 0.0
    spin: float = 0.0                # whole body yaw, + = right

    def but(self, **kw):
        return replace(self, **kw)


NEUTRAL = A()


def _leg_with_toe(rot, toe_json_yaw):
    """[pitch, 0, roll] (deg) -> [pitch', yaw, roll'] pointing the leg the same way with the foot turned."""
    if abs(toe_json_yaw) < 1e-9:
        return list(rot)
    p, _, r = (math.radians(v) for v in rot)
    d = np.array([-math.sin(r) * math.cos(p), math.cos(r) * math.cos(p), math.sin(p)])
    y = math.radians(toe_json_yaw)
    if abs(d[2]) > math.cos(y) - 1e-6:
        raise rig.SolveError("toe yaw %.0f impossible for a leg pitched %.0f" % (toe_json_yaw, rot[0]))
    sp = d[2] / math.cos(y)
    cp = math.sqrt(1 - sp * sp)
    a, b = math.sin(y) * sp, cp
    r2 = math.atan2(d[1], d[0]) - math.atan2(b, a)
    r2 = (r2 + math.pi) % (2 * math.pi) - math.pi
    out = [math.degrees(math.asin(sp)), toe_json_yaw, math.degrees(r2)]
    # self-check against the ModelPart order (Z * Y * X, as water_preview.rot_zyx)
    x, yy, z = (math.radians(v) for v in out)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(yy), math.sin(yy), math.cos(z), math.sin(z)
    mx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    my = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    mz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    got = mz @ my @ mx @ np.array([0.0, 1.0, 0.0])
    assert np.allclose(got, d, atol=1e-6), (rot, toe_json_yaw, out)
    return out


def solve(p):
    """A -> ({(bone, channel): [x, y, z]}, info)."""
    rp = rig.Pose(ra=p.ra, la=p.la, tyaw=p.tyaw, tpitch=p.tpitch, lean=p.lean, roll=p.roll, hip=p.hip,
                  rf=p.rf, lf=p.lf, sink=p.sink, rise=p.rise,
                  head=(p.gaze[0], p.tyaw + p.gaze[1], p.gaze[2]), head_fwd=p.head_fwd, shrug=p.shrug)
    ch, info = rig.solve(rp)
    ch[("right_leg", "rotation")] = _leg_with_toe(ch[("right_leg", "rotation")], p.rtoe)
    ch[("left_leg", "rotation")] = _leg_with_toe(ch[("left_leg", "rotation")], -p.ltoe)
    b = ch[("body", "rotation")]
    ch[("body", "rotation")] = [b[0], float(p.spin), b[2]]
    # lifted feet: how far the sole of a straight swinging leg dips below the floor
    R = rig.body_matrix(p.lean, p.roll)
    soles = []
    for side, sign, foot in (("right", 1.0, p.rf), ("left", -1.0, p.lf)):
        if foot[0] != "d":
            continue
        hip = R @ (np.array([sign * rig.HIP_R, 0, rig.HIP_UP]) - [0, 0, rig.BODY_PIVOT_UP]) + [0, 0, rig.BODY_PIVOT_UP]
        hip = hip + np.array([p.hip[0], p.hip[1], info["drop"]])
        d = rig.leg_dir_model_to_char(foot[1], foot[2] if side == "right" else -foot[2])
        soles.append(float(hip[2] + d[2] * rig.LEG_PX - rig.GROUND))
    info["sole"] = min(soles) if soles else 0.0
    return ch, info


# ==========================================================================================================
# Clip table
# ==========================================================================================================

CLIPS = {}     # name -> dict(keys, offsets, title)
STRIKES = {}   # release-slot clip -> seconds into the clip at which the effect appears (end of the anticipation)

ISO, IOC, IOQ, IOQUART = "easeInOutSine", "easeInOutCubic", "easeInOutQuad", "easeInOutQuart"
OSIN, OCUB, OQUART, OEXPO, OBACK, OCIRC, OQUAD = ("easeOutSine", "easeOutCubic", "easeOutQuart", "easeOutExpo",
                                                   "easeOutBack", "easeOutCirc", "easeOutQuad")
ISIN, ICUB, IQUART, IEXPO, ICIRC, IQUAD, IBACK = ("easeInSine", "easeInCubic", "easeInQuart", "easeInExpo",
                                                   "easeInCirc", "easeInQuad", "easeInBack")
LIN, STEP = "linear", "step"


def clip(name, title, keys, offsets=None, strike=None):
    if name in CLIPS:
        raise SystemExit("duplicate clip " + name)
    CLIPS[name] = dict(keys=keys, offsets=offsets or BAGUA, title=title)
    if strike is not None:
        STRIKES[name] = strike


def wrap(t, pose, ease_after):
    """A completed whole turn at time t: the pose at spin -360/+360 (held one tick), then the same pose at 0."""
    return [(t, pose, STEP), (round(t + 0.05, 2), pose.but(spin=0.0), ease_after)]


def cycle(t0, poses, dt, eases):
    """Evenly spaced keys."""
    return [(round(t0 + i * dt, 3), p, eases[i % len(eases)]) for i, p in enumerate(poses)]


# ---------------------------------------------------------------- shared stances (px, body frame)
H = rig.HIP_R
NAT_R, NAT_L = G(H, 0), G(-H, 0)
TOG_R, TOG_L = G(1.0, 0), G(-1.0, 0)            # feet together
SW_R, SW_L = G(3.0, 0), G(-3.0, 0)              # shoulder width
WIDE_R, WIDE_L = G(5.0, 0.2), G(-5.0, 0.2)      # low, wide (the one-frame landing stance)

# ---------------------------------------------------------------- the Baguazhang guard [R] 4.2
# Walking the circle counter-clockwise, centre on the LEFT: torso turned in (tyaw -), lead (left) palm out
# toward the centre at eye height, rear (right) hand under the lead elbow, gaze over the lead hand, knees bent.
GUARD = A(tyaw=-42, la=(-102, 26, 6), ra=(-68, -36, 0), lean=4, roll=2, hip=(0.0, 0.3),
          lf=G(-1.2, 3.0), rf=G(2.2, -2.6), ltoe=16, rtoe=-14, sink=1.4, gaze=(4, -8, 0))
# Mid-step of the circle walk: the right foot has stepped through and landed toe-in (kou bu) in front.
GUARD_KOU = GUARD.but(rf=G(0.4, 3.0), rtoe=-30, lf=G(-2.2, -2.6), ltoe=12, hip=(-0.2, 0.3), tyaw=-46,
                      la=(-104, 30, 10), ra=(-70, -38, 4), gaze=(4, -10, 0))


def guard_settle(g=GUARD):
    """Follow-through end: the guard with the weight sinking back (the 'settle')."""
    return g.but(sink=1.8, lean=2, hip=(0.0, -0.4), la=(-96, 24, 6), ra=(-62, -34, 0))


# ==========================================================================================================
# 0  The Bagua walk itself: shared windup / loop (Air Shield, Air Pull, Concussive Wake, Yangchen)
# ==========================================================================================================
clip("air_bagua_windup", "Bagua - open the circle: gather, coil, step into the guard", [
    (0.0, NEUTRAL, ISO),
    # gather: palms press down at the hips, weight sinks, gaze drops (the inhale)
    (0.3, NEUTRAL.but(ra=(-22, -8, 14), la=(-22, -8, 14), sink=1.0, gaze=(14, 0, 0), shrug=-0.4), IOC),
    # coil the other way first: torso turns right, right palm rises across, left foot lifts to step
    (0.6, NEUTRAL.but(tyaw=18, ra=(-70, -20, 4), la=(-40, 10, 18), lf=D(-24, 6), rf=G(1.6, -0.6), sink=1.2,
                      gaze=(6, 10, 0), hip=(0.6, -0.2)), OBACK),
    (1.0, GUARD, None)])

clip("air_bagua_loop", "Bagua - circle walking (mud-step, kou bu / bai bu), lead palm to the centre", [
    (0.0, GUARD, ISO),
    (0.3, GUARD.but(hip=(-0.6, 1.2), rf=D(16, 8), sink=1.5, la=(-104, 28, 8)), IOQ),
    (0.6, GUARD.but(hip=(-0.4, 1.8), rf=D(-30, 10), rtoe=-20, lf=G(-1.4, 0.6), sink=1.5, la=(-104, 30, 10)), OSIN),
    (1.0, GUARD_KOU, ISO),
    (1.3, GUARD_KOU.but(hip=(0.4, 1.2), lf=D(16, 6), ltoe=8, sink=1.5, la=(-100, 26, 6)), IOQ),
    (1.6, GUARD_KOU.but(hip=(0.2, 1.8), lf=D(-30, 10), ltoe=24, rf=G(1.4, 0.6), sink=1.5, la=(-102, 24, 6)), OSIN),
    (2.0, GUARD, None)])

# ==========================================================================================================
# 1  Air Blast: AA-4 lunge (hold) -> AA-1 long line (release); kick = front snap from a circling step;
#    push = both palms out, walking sideways around the target
# ==========================================================================================================
# AA-4 [S]: deep forward lunge, lead (left) hand up in front of the face, rear arm swept back, lean ~20
BLAST = A(tyaw=22, la=(-128, 30, 6), ra=(34, 4, 16), lean=14, lf=G(-2.0, 5.0), rf=G(2.8, -4.6), ltoe=6, rtoe=-24,
          sink=1.6, gaze=(-4, -24, 0), hip=(0.0, 0.6))
clip("air_blast_windup", "Air Blast - turning waist, elbow drawn back on a shallow arc step (to AA-4)", [
    (0.0, NEUTRAL, ISO),
    # the waist turns the other way, the right elbow draws back, the left foot lifts on the arc step
    (0.35, NEUTRAL.but(tyaw=-28, ra=(28, 0, 20), la=(-62, 24, 16), lf=D(-22, 12), rf=G(1.8, -0.8), hip=(0.8, -0.4),
                       sink=1.0, gaze=(4, 28, 0)), OBACK),
    (0.8, BLAST, None)])
clip("air_blast_loop", "Air Blast - hold the AA-4 lunge, palm breathing forward", [
    (0.0, BLAST, ISO),
    (0.6, BLAST.but(la=(-134, 26, 4), lean=17, sink=1.9, tyaw=26, ra=(40, 4, 18), gaze=(-6, -26, 0)), ISO),
    (1.2, BLAST, None)])
# AA-1 [S]: on one leg, rear leg lifted horizontal behind, torso pitched forward, a punch at shoulder height:
# one long line from the rear foot to the fist (the world-horizontal punch needs pitch -90 - lean).
AA1 = A(tyaw=-30, ra=(-128, -4, 0), la=(10, 0, 22), lean=40, lf=G(-0.6, 1.2), rf=D(78, 4), ltoe=10,
        hip=(-1.0, 1.6), sink=0.6, gaze=(-30, 30, 0))
clip("air_blast_release", "Air Blast - coil, AA-1 long-line punch off the turning waist, circling step out", [
    (0.0, BLAST, ISIN),
    (0.15, BLAST.but(tyaw=34, ra=(26, 0, 12), la=(-92, 0, 0), sink=2.0, lean=10, gaze=(0, -34, 0)), OEXPO),
    (0.3, AA1, LIN),
    (0.45, AA1.but(lean=42, ra=(-130, -4, 0), rf=D(82, 6)), IOC),
    (0.7, GUARD.but(rf=G(2.0, 2.2), rtoe=34, lf=G(-2.0, -1.6), tyaw=-24, sink=1.2, lean=6, gaze=(4, 0, 0)), ISO),
    (1.0, NEUTRAL, None)], strike=0.3)

# The ground sweep: a deep crouch (the body ~0.4 block lower, sink 6.4 px) on the planted left leg, the right leg
# swept low and wide across the floor, the arms thrown out for balance (the show's low kick that rakes the street).
CROUCH_PX = 2.4   # on top of the ~4.2 px the wide planted leg already gives: the body ends ~0.4 block lower
KICK = A(tyaw=14, rf=D(-82, 22), lf=G(-9.0, 6.0), ltoe=16, hip=(-0.4, 0.4), lean=14, la=(-64, 54, 40),
         ra=(-20, 30, 52), sink=CROUCH_PX, gaze=(18, -10, 0))
clip("air_blast_kick_release", "Air Blast kick - drop into a deep crouch, low sweeping leg raking the ground", [
    (0.0, BLAST, ISO),
    # drop: the weight sinks onto the left leg and the rear leg gathers low
    (0.25, BLAST.but(tyaw=0, lf=G(-7.5, 4.5), ltoe=20, rf=D(-60, 8), rtoe=0, hip=(-0.6, 0.5), lean=8, la=(-92, 36, 20),
                     ra=(-44, -16, 6), sink=CROUCH_PX, gaze=(14, 0, 0)), OQUART),
    (0.35, KICK, LIN),
    (0.5, KICK.but(rf=D(-88, 46), tyaw=-6, lean=16, hip=(-0.2, 0.6)), ICUB),
    (0.75, A(tyaw=-24, rf=G(2.0, 2.6), rtoe=30, lf=G(-1.8, -1.6), ltoe=0, hip=(0.4, 0.6), sink=2.4, lean=6,
             la=(-96, 30, 6), ra=(-62, -34, 0), gaze=(4, -6, 0)), ISO),
    (1.2, NEUTRAL, None)], strike=0.35)

PUSH = A(ra=(-86, -8, 6), la=(-86, -8, 6), shrug=-0.8, lean=8, sink=1.6, rf=G(3.0, 0.2), lf=G(-3.0, 0.2),
         tyaw=0, gaze=(4, 0, 0))
# Roku's jet: both palms joined side by side in front of the face (the cone starts at the joined palms), then driven forward.
TOGETHER = PUSH.but(ra=(-106, -16, 0), la=(-106, -16, 0), shrug=-0.4, lean=4, gaze=(2, 0, 0))
clip("air_blast_push_release", "Air Blast push - palms joined at the face, driven forward, walking sideways round", [
    (0.0, TOGETHER, ISO),
    (0.3, TOGETHER, OEXPO),      # the first 6 ticks of the release: palms together at face height
    (0.45, PUSH.but(rf=D(2, 22), hip=(-0.8, 0), ra=(-90, -6, 4), la=(-90, -6, 4), sink=1.7, roll=-2, tyaw=8), ISO),
    (0.85, PUSH.but(rf=G(4.6, 0.0), lf=G(-1.6, 0.4), ltoe=-14, hip=(0.8, 0), ra=(-84, -10, 8), la=(-84, -10, 8),
                    lean=10, roll=2), ISO),
    (1.25, PUSH.but(rf=G(3.4, 0.0), lf=D(4, 12), hip=(1.4, 0), ra=(-90, -6, 4), la=(-90, -6, 4), sink=1.7, roll=2,
                    tyaw=-8), ISO),
    (1.6, TOGETHER, None)], strike=0.2)

# ==========================================================================================================
# 2  Air Ball: the fruit-pie stance - square up, roll a sphere between the palms, the whole body turns
# ==========================================================================================================
BALL = A(ra=(-80, -30, 0), la=(-62, -30, 0), rf=G(2.8, 0.0), lf=G(-2.8, 0.2), sink=1.4, lean=6,
         gaze=(16, 0, 0), tyaw=4)
BALL_B = BALL.but(ra=(-62, -30, 0), la=(-80, -30, 0), tyaw=-4, hip=(-0.4, 0))
clip("air_ball_windup", "Air Ball - palms circle up from the hips and face, the orbit forms", [
    (0.0, NEUTRAL, ISO),
    (0.35, NEUTRAL.but(ra=(-28, 6, 22), la=(-28, 6, 22), lf=D(-12, 16), rf=G(2.4, 0), hip=(0.6, 0), sink=0.6,
                       gaze=(10, 0, 0)), IOC),
    (0.7, BALL.but(ra=(-104, -16, 6), la=(-44, -22, 0), tyaw=12, hip=(0.4, 0)), OSIN),
    (1.0, BALL, None)])
clip("air_ball_loop", "Air Ball - the orbit tightens: top and bottom palms trade places", [
    (0.0, BALL, ISO),
    (0.3, BALL.but(ra=(-70, -34, 0), la=(-70, -34, 0), sink=1.7, tyaw=10, hip=(0.5, 0)), ISO),
    (0.6, BALL_B, ISO),
    (0.9, BALL.but(ra=(-72, -36, 0), la=(-72, -36, 0), sink=1.7, tyaw=-10, hip=(-0.5, 0)), ISO),
    (1.2, BALL, None)])
BALL_COIL = BALL.but(tyaw=42, ra=(-36, -10, 10), la=(-58, -42, 0), lean=-2, hip=(0.8, -0.6), sink=1.9,
                     rf=G(3.0, -1.0), gaze=(8, -40, 0))
BALL_THROW = A(tyaw=-40, ra=(-94, 0, 0), la=(-66, -24, 4), lean=10, rf=G(1.6, 3.2), rtoe=10, lf=G(-2.6, -2.4),
               ltoe=20, hip=(0.0, 1.0), sink=1.3, gaze=(-2, 38, 0))
clip("air_ball_release", "Air Ball - coil to the hip, the whole body turns, off the palm, spin through", [
    (0.0, BALL, IOC),
    (0.3, BALL_COIL, OEXPO),
    (0.45, BALL_THROW, OCUB),
    (0.6, BALL_THROW.but(spin=-90, tyaw=-30, ra=(-80, 20, 20), la=(-40, 30, 30), lean=4), LIN),
    (0.8, BALL_THROW.but(spin=-250, tyaw=-10, ra=(-60, 30, 40), la=(-50, 30, 40), lean=0, rf=G(2.4, 0.6),
                         lf=G(-2.4, -0.6), sink=1.0, gaze=(4, 0, 0)), OSIN),
] + wrap(1.0, guard_settle().but(spin=-360), ISO) + [
    (1.3, NEUTRAL, None)], strike=0.45)
clip("air_ball_levitate_release", "Air Ball levitate - scoop low, raise the sphere overhead, carry it", [
    (0.0, BALL, IOC),
    (0.3, BALL.but(ra=(-34, -26, 0), la=(-34, -26, 0), sink=2.4, lean=18, gaze=(28, 0, 0)), OBACK),
    (0.55, BALL.but(ra=(-150, -18, 8), la=(-150, -18, 8), sink=0.0, rise=0.4, lean=-6, gaze=(-24, 0, 0),
                    rf=G(2.4, 0), lf=G(-2.4, 0)), ISO),
    (0.95, BALL.but(ra=(-144, -16, 10), la=(-144, -16, 10), sink=0.5, lean=-4, hip=(0.6, 0), tyaw=8, roll=-2,
                    gaze=(-20, 0, 0), rf=G(2.4, 0), lf=G(-2.4, 0)), IOC),
    (1.2, guard_settle(), ISO),
    (1.5, NEUTRAL, None)], strike=0.55)

# ==========================================================================================================
# 3  Air Shield: the travelling circular parry; stunning stance; the cocoon (vertical jumping spin)
# ==========================================================================================================
PARRY_R = A(spin=-35, tyaw=-24, ra=(-84, -44, 0), la=(-36, 14, 16), lf=G(-1.4, 2.4), ltoe=20, rf=G(2.4, -2.0),
            rtoe=-10, sink=1.6, lean=4, gaze=(2, -6, 0))
PARRY_L = A(spin=35, tyaw=24, la=(-84, -44, 0), ra=(-36, 14, 16), rf=G(1.4, 2.4), rtoe=20, lf=G(-2.4, -2.0),
            ltoe=-10, sink=1.6, lean=4, gaze=(2, 6, 0))
clip("air_shield_release", "Air Shield - forearm sweeps the centreline while the rear foot steps around", [
    (0.0, PARRY_R, ISO),
    (0.4, PARRY_R.but(spin=0, tyaw=0, ra=(-60, 10, 20), la=(-62, 10, 20), rf=D(10, 26), sink=1.4,
                      gaze=(0, 0, 0)), OSIN),
    (0.8, PARRY_L, ISO),
    (1.2, PARRY_L.but(spin=0, tyaw=0, la=(-60, 10, 20), ra=(-62, 10, 20), lf=D(10, 26), sink=1.4,
                      gaze=(0, 0, 0)), OSIN),
    (1.6, PARRY_R, None)], strike=0.15)
STUN_ABSORB = A(rf=WIDE_R, lf=WIDE_L, sink=2.4, lean=-8, tyaw=28, ra=(-56, -34, 0), la=(-70, -30, 0),
                hip=(0.0, -0.8), gaze=(4, -28, 0))
STUN_RETURN = A(rf=G(4.4, -1.0), lf=G(-4.0, 1.4), sink=2.0, lean=12, tyaw=0, ra=(-90, -8, 0), la=(-90, -8, 0),
                hip=(0.0, 1.4), gaze=(-2, 0, 0))
clip("air_shield_stance_release", "Air Shield stunning stance - absorb into the horse, circle, return the blast", [
    (0.0, GUARD, OCUB),
    (0.25, STUN_ABSORB, IOC),
    (0.35, STUN_ABSORB.but(tyaw=34, ra=(-30, 20, 20), la=(-40, 20, 20), sink=2.6), OEXPO),
    (0.45, STUN_RETURN, LIN),
    (0.7, STUN_RETURN.but(ra=(-88, -6, 0), la=(-88, -6, 0)), IOC),
    (0.95, guard_settle(), ISO),
    (1.2, NEUTRAL, None)], strike=0.45)
COCOON_WRAP = A(ra=(-74, -56, -6), la=(-74, -56, -6), rf=D(-36, 8), lf=D(-14, 4), rise=6.0, lean=4,
                gaze=(10, 0, 0), shrug=0.6)
COCOON_OPEN = A(ra=(-24, 10, 88), la=(-24, 10, 88), rf=D(-8, 12), lf=D(-8, 12), rise=3.0, lean=-6,
                gaze=(-12, 0, 0))
clip("air_shield_cocoon_release", "Air Shield cocoon - crouch, jump, spin with the arms wrapped, fling open", [
    (0.0, GUARD, ICUB),
    (0.3, A(rf=SW_R, lf=SW_L, sink=2.6, lean=18, spin=30, ra=(-66, -50, 0), la=(-66, -50, 0), gaze=(20, 0, 0)),
     OCIRC),
    (0.5, COCOON_WRAP.but(spin=-120), LIN),
    (0.7, COCOON_WRAP.but(spin=-300, rise=6.5), OSIN),
] + wrap(0.8, COCOON_WRAP.but(spin=-360, rise=6.0, ra=(-76, -50, 10), la=(-76, -50, 10)), OEXPO) + [
    (1.0, COCOON_OPEN, ICUB),
    (1.2, A(rf=WIDE_R, lf=WIDE_L, sink=2.2, lean=12, ra=(-16, 6, 56), la=(-16, 6, 56), gaze=(10, 0, 0)), ISO),
    (1.5, guard_settle(), ISO),
    (1.8, NEUTRAL, None)], strike=0.5)

# ==========================================================================================================
# 4  Air Swipe: AA-5 low-outside start, discus turn to high-across, the body still rotating
# ==========================================================================================================
# AA-5 [S]: low lunge to the floor, the striking arm low and outside, torso wound away (tyaw + = left shoulder in)
SWIPE = A(tyaw=38, ra=(-22, 40, 38), la=(-40, -30, -6), lf=G(-3.6, 3.4), ltoe=10, rf=G(3.8, -3.0), rtoe=24,
          sink=2.4, lean=18, gaze=(6, -36, 0), hip=(0.4, 0.0))
clip("air_swipe_windup", "Air Swipe - step out, arms rise in an arc, wind down into the AA-5 lunge", [
    (0.0, NEUTRAL, ISO),
    (0.35, NEUTRAL.but(tyaw=-14, ra=(-70, 24, 30), la=(-66, 24, 30), rf=D(8, 22), lf=G(-2.0, 0.6), sink=0.8,
                       hip=(-0.6, 0), gaze=(-4, 14, 0)), IOC),
    (0.9, SWIPE, None)])
clip("air_swipe_loop", "Air Swipe - held low and wound, the arm drifting outside", [
    (0.0, SWIPE, ISO),
    (0.6, SWIPE.but(tyaw=44, ra=(-18, 46, 44), sink=2.6, lean=20, gaze=(10, -38, 0)), ISO),
    (1.2, SWIPE, None)])
SWIPE_MID = A(tyaw=0, ra=(-92, 0, 6), la=(-30, -10, 10), lf=G(-2.6, 2.6), rf=G(3.2, -2.0), rtoe=10, sink=1.2,
              lean=8, gaze=(0, 0, 0), hip=(0.0, 0.6))
SWIPE_HIGH = A(tyaw=-46, ra=(-128, -52, 10), la=(-22, 20, 30), lf=G(-1.8, 1.6), ltoe=30, rf=G(2.6, -2.4),
               sink=0.6, lean=0, gaze=(-8, 40, 0), spin=-60)
clip("air_swipe_release", "Air Swipe - deeper wind, the crescent leaves mid-arc, high-across, full turn", [
    (0.0, SWIPE, ISIN),
    (0.15, SWIPE.but(tyaw=50, ra=(-14, 48, 46), sink=2.6, gaze=(8, -46, 0)), OCUB),
    (0.4, SWIPE_MID, OSIN),
    (0.6, SWIPE_HIGH, LIN),
    (0.85, SWIPE_HIGH.but(spin=-220, tyaw=-30, ra=(-100, -20, 40), la=(-60, 30, 50), sink=0.8, gaze=(0, 10, 0)),
     OSIN),
] + wrap(1.1, guard_settle().but(spin=-360), ISO) + [
    (1.4, NEUTRAL, None)], strike=0.4)
CATCH = A(tyaw=-24, la=(-96, 14, 0), ra=(-40, -10, 10), lean=-6, sink=2.0, lf=G(-2.6, 2.2), rf=G(3.0, -2.2),
          gaze=(-2, 24, 0))
clip("air_swipe_redirect_release", "Air Swipe redirect - catch on the palm, turn with it, send it back", [
    (0.0, SWIPE, OCUB),
    (0.25, CATCH, ISO),
    (0.4, CATCH.but(spin=150, tyaw=10, la=(-64, 40, 30), ra=(-60, 30, 30), sink=1.6, lean=0, gaze=(0, 0, 0)), IQUAD),
] + wrap(0.55, A(spin=360, tyaw=-36, ra=(-94, -6, 0), la=(-30, 10, 20), lean=12, lf=G(-2.6, 2.6), rf=G(2.8, -2.4),
                sink=1.6, hip=(0.0, 1.2), gaze=(-4, 36, 0)), OEXPO) + [
    (0.9, A(tyaw=-40, ra=(-90, -4, 0), la=(-24, 10, 20), lean=14, lf=G(-2.6, 2.6), rf=G(2.8, -2.4), sink=1.8,
            hip=(0.0, 1.4), gaze=(-4, 40, 0)), ISO),
    (1.15, guard_settle(), ISO),
    (1.4, NEUTRAL, None)], strike=0.55)

# ==========================================================================================================
# 5  Air Pull: the arm reaches open-palmed, hooks, and the pull is the bender's own spin away
# ==========================================================================================================
REACH = A(tyaw=26, la=(-94, 4, 0), ra=(-20, 10, 14), lean=10, lf=G(-1.4, 4.0), ltoe=10, rf=G(2.4, -2.8), sink=1.4,
          hip=(0.0, 1.0), gaze=(-4, -26, 0))
clip("air_pull_release", "Air Pull - reach, hook the palm, spin away (the turn is the pull)", [
    (0.0, GUARD, OCUB),
    (0.2, REACH, IQUART),
    (0.35, REACH.but(la=(-72, -18, -30), lean=2, hip=(0.0, 0.0), gaze=(-2, -26, 0)), ISIN),
    (0.55, REACH.but(spin=-120, tyaw=10, la=(-20, 10, 20), ra=(-70, 40, 40), lean=-2, lf=G(-2.4, 1.0),
                     rf=G(2.4, -1.0), hip=(0, 0), sink=1.6, gaze=(0, 0, 0)), LIN),
    (0.8, REACH.but(spin=-280, tyaw=-20, la=(20, 10, 14), ra=(-90, 30, 30), lean=0, lf=G(-2.4, 1.0),
                    rf=G(2.4, -1.0), hip=(0, 0), sink=1.4, gaze=(0, 0, 0)), OSIN),
] + wrap(1.0, guard_settle().but(spin=-360), ISO) + [
    (1.3, NEUTRAL, None)], strike=0.35)
clip("air_pull_augment_release", "Air Pull augment - palm drawn to the ear, sweeps the object on", [
    (0.0, GUARD, ICUB),
    (0.15, GUARD.but(tyaw=30, ra=(-150, 10, 34), la=(-60, 20, 10), sink=1.9, lean=0, gaze=(0, -30, 0)), OQUART),
    (0.3, GUARD.but(tyaw=-34, ra=(-112, -8, 0), la=(-30, 20, 20), lean=8, rf=G(2.0, 1.4), rtoe=20,
                    lf=G(-1.8, -1.6), sink=1.3, gaze=(-6, 34, 0)), OSIN),
    (0.6, GUARD.but(spin=-40, tyaw=-46, ra=(-56, -30, 10), la=(-20, 20, 24), lean=4, rf=G(2.0, 1.4), rtoe=30,
                    lf=G(-1.8, -1.6), sink=1.6, gaze=(2, 40, 0)), ISO),
    (1.0, NEUTRAL, None)], strike=0.3)
clip("air_pull_gather_release", "Air Pull gather - arms open wide, sweep in on a full turn, fold to the chest", [
    (0.0, GUARD, IOC),
    (0.35, A(ra=(-30, 16, 82), la=(-30, 16, 82), rf=WIDE_R, lf=WIDE_L, sink=2.0, lean=-4, gaze=(-10, 0, 0)), ICUB),
    (0.55, A(spin=90, ra=(-84, -10, 24), la=(-84, 30, 50), rf=G(3.0, 0), lf=G(-3.0, 0), sink=1.6, lean=4,
             gaze=(0, 0, 0)), LIN),
    (0.85, A(spin=270, ra=(-66, -46, 0), la=(-66, -46, 0), rf=G(2.4, 0), lf=G(-2.4, 0), sink=1.4, lean=6,
             gaze=(8, 0, 0)), OSIN),
] + wrap(1.1, guard_settle().but(spin=360), ISO) + [
    (1.5, NEUTRAL, None)], strike=0.55)

# ==========================================================================================================
# 6  Wind Run: pitched past the fall point, arms trailing back low; the wall stride cuts down and back
# ==========================================================================================================
RUN_R = A(lean=26, ra=(48, 0, 14), la=(42, 0, 14), rf=G(1.6, 4.0), lf=D(40, 4), sink=1.0, gaze=(-18, 0, 0),
          rtoe=6, tyaw=-8)
RUN_PASS_R = A(lean=28, ra=(56, 0, 16), la=(50, 0, 16), rf=G(1.4, 0.4), lf=D(-24, 6), sink=1.6, rise=0.0,
               gaze=(-20, 0, 0))
RUN_L = RUN_R.but(lf=G(-1.6, 4.0), rf=D(40, 4), ltoe=6, rtoe=0, ra=(42, 0, 14), la=(48, 0, 14), tyaw=8)
RUN_PASS_L = RUN_PASS_R.but(lf=G(-1.4, 0.4), rf=D(-24, 6), ra=(50, 0, 16), la=(56, 0, 16))
clip("air_wind_run_windup", "Wind Run - rock back, pitch forward past the fall point, arms whip back", [
    (0.0, NEUTRAL, ISO),
    (0.3, NEUTRAL.but(lean=-5, ra=(-40, 0, 10), la=(-40, 0, 10), lf=G(-1.8, -2.4), sink=1.4, gaze=(4, 0, 0)), ICUB),
    (0.5, RUN_PASS_R.but(lean=20), OQUAD),
    (0.7, RUN_R, None)], offsets=EVEN)
clip("air_wind_run_loop", "Wind Run - the light airbender sprint, two strides", cycle(
    0.0, [RUN_R, RUN_PASS_R.but(lf=D(-30, 6)), RUN_L, RUN_PASS_L.but(rf=D(-30, 6)), RUN_R], 0.2,
    [OSIN, ISIN]), offsets=EVEN, strike=0.05)
WALL_R = A(lean=8, ra=(-70, 0, 8), la=(44, 0, 12), rf=D(-50, 4), lf=D(30, 4), rise=1.0, gaze=(-6, 0, 0), tyaw=10)
WALL_L = A(lean=8, la=(-70, 0, 8), ra=(44, 0, 12), lf=D(-50, 4), rf=D(30, 4), rise=1.0, gaze=(-6, 0, 0), tyaw=-10)
clip("air_wind_run_wall_release", "Wind Run wall - long strides, the arms cut down and back each step", [
    (0.0, WALL_R, ICUB),
    (0.2, WALL_R.but(ra=(30, 0, 12), la=(-20, 0, 8), rf=D(-10, 4), lf=D(-10, 4), rise=0.4), OCUB),
    (0.4, WALL_L, ICUB),
    (0.6, WALL_L.but(la=(30, 0, 12), ra=(-20, 0, 8), rf=D(-10, 4), lf=D(-10, 4), rise=0.4), OCUB),
    (0.8, WALL_R, None)], offsets=EVEN, strike=0.05)

# ==========================================================================================================
# 7  Air Bomb: crossed chest, knees loading; landing fling; leap-and-drive shockwave; navel -> expansion
# ==========================================================================================================
CROSS = A(ra=(-64, -46, 0), la=(-64, -46, 0), rf=SW_R, lf=SW_L, sink=2.2, lean=10, gaze=(16, 0, 0), shrug=0.4)
clip("air_bomb_windup", "Air Bomb - arms rise and open, then fold crossed at the chest, knees load", [
    (0.0, NEUTRAL, ISO),
    (0.4, NEUTRAL.but(ra=(-104, 40, 52), la=(-104, 40, 52), rf=G(2.4, 0), lf=D(-6, 18), rise=0.4, lean=-4,
                      gaze=(-12, 0, 0), tpitch=-6), ICUB),
    (0.75, CROSS.but(sink=1.4, ra=(-80, -40, 0), la=(-80, -40, 0)), OQUART),
    (1.0, CROSS, None)])
clip("air_bomb_loop", "Air Bomb - compressing, sinking tighter", [
    (0.0, CROSS, ISO),
    (0.6, CROSS.but(ra=(-58, -52, -4), la=(-58, -52, -4), sink=2.6, lean=14, tpitch=6, gaze=(22, 0, 0), shrug=0.8),
     ISO),
    (1.2, CROSS, None)])
FLUNG = A(ra=(12, 0, 62), la=(12, 0, 62), rf=WIDE_R, lf=WIDE_L, sink=2.7, lean=16, gaze=(20, 0, 0))
clip("air_bomb_release", "Air Bomb - knees absorb, arms fling out and down, one frame low, rise to the circle", [
    (0.0, CROSS, IQUAD),
    (0.15, CROSS.but(sink=2.7, ra=(-54, -54, -6), la=(-54, -54, -6), lean=16), OEXPO),
    (0.3, FLUNG, LIN),
    (0.4, FLUNG.but(ra=(10, 0, 58), la=(10, 0, 58)), IOC),
    (0.75, GUARD.but(sink=1.6), ISO),
    (1.05, GUARD_KOU, ISO),
    (1.4, NEUTRAL, None)], strike=0.3)
LEAP = A(ra=(-170, 10, 12), la=(-170, 10, 12), rf=D(-30, 8), lf=D(-8, 6), rise=8.0, lean=-4, gaze=(-20, 0, 0))
DRIVE = A(ra=(6, 0, 64), la=(6, 0, 64), rf=WIDE_R, lf=WIDE_L, sink=2.7, lean=20, gaze=(26, 0, 0))
clip("air_bomb_shockwave_release", "Air Bomb shockwave - crouch, leap, tuck at the apex, drive down", [
    (0.0, CROSS, ICUB),
    (0.2, CROSS.but(sink=2.7, ra=(40, 10, 20), la=(40, 10, 20), lean=22, gaze=(10, 0, 0)), OCIRC),
    (0.4, LEAP, OSIN),
    (0.55, LEAP.but(rise=9.0, rf=D(-56, 10), lf=D(-40, 10), ra=(-150, 30, 40), la=(-150, 30, 40), lean=4), ICUB),
    (0.7, DRIVE, LIN),
    (0.9, DRIVE.but(ra=(4, 0, 60), la=(4, 0, 60)), IOC),
    (1.4, guard_settle(), ISO),
    (1.8, NEUTRAL, None)], strike=0.7)
NAVEL = A(ra=(-26, -30, -4), la=(-26, -30, -4), rf=SW_R, lf=SW_L, sink=2.0, lean=12, shrug=-0.6,
          gaze=(26, 0, 0))
EXPAND = A(ra=(-34, 12, 86), la=(-34, 12, 86), rf=G(4.4, 0), lf=G(-4.4, 0), sink=0.6, lean=-10, rise=0.3,
           gaze=(-22, 0, 0), shrug=0.6)
clip("air_bomb_explosion_release", "Air Bomb explosion - everything drawn to the navel, held, full expansion", [
    (0.0, CROSS, ISO),
    (0.35, NAVEL, LIN),
    (0.6, NAVEL.but(sink=2.4, ra=(-24, -34, -6), la=(-24, -34, -6), lean=14), IEXPO),
    (0.75, EXPAND, LIN),
    (1.05, EXPAND.but(ra=(-38, 12, 90), la=(-38, 12, 90), lean=-12), IOC),
    (1.6, guard_settle(), ISO),
    (2.2, NEUTRAL, None)], strike=0.75)

# ==========================================================================================================
# 8  Breath of Wind: AA-7 inhale with BOTH ARMS RAISED (R4B-BREATH-ARMS), the exhale drives the head forward
# ==========================================================================================================
INHALE = A(ra=(-152, -4, 34), la=(-152, -4, 34), rf=TOG_R, lf=TOG_L, lean=-6, shrug=1.0, rise=0.3,
           gaze=(-12, 0, 0))
clip("air_breath_windup", "Breath of Wind - feet together, arms rise from the sides, the deep inhale (AA-7)", [
    (0.0, NEUTRAL, ISO),
    (0.4, NEUTRAL.but(ra=(-26, 0, 50), la=(-26, 0, 50), rf=TOG_R, lf=TOG_L, sink=0.8, gaze=(10, 0, 0),
                      shrug=-0.4), IOC),
    (0.85, INHALE.but(ra=(-118, 10, 52), la=(-118, 10, 52), lean=-3, rise=0.0, tpitch=-5, gaze=(-6, 0, 0)), OSIN),
    (1.2, INHALE, None)], offsets=EVEN)
clip("air_breath_loop", "Breath of Wind - the held inhale, chest rising", [
    (0.0, INHALE, ISO),
    (0.8, INHALE.but(ra=(-156, -4, 30), la=(-156, -4, 30), shrug=1.4, lean=-8, rise=0.5, tpitch=-5, gaze=(-16, 0, 0)),
     ISO),
    (1.6, INHALE, None)], offsets=EVEN)
EXHALE = A(ra=(28, 0, 24), la=(28, 0, 24), lean=14, head_fwd=1.6, gaze=(6, 0, 0), lf=G(-1.4, 3.0),
           rf=G(1.8, -1.6), sink=1.2, shrug=-0.6)
clip("air_breath_release", "Breath of Wind - a held beat further back, then the head drives forward", [
    (0.0, INHALE, ICUB),
    (0.2, INHALE.but(lean=-10, ra=(-160, -4, 28), la=(-160, -4, 28), gaze=(-22, 0, 0)), OEXPO),
    (0.4, EXHALE, LIN),
    (0.75, EXHALE.but(lean=16, head_fwd=2.0, ra=(34, 0, 26), la=(34, 0, 26)), IOC),
    (1.1, guard_settle(), ISO),
    (1.6, NEUTRAL, None)], strike=0.4)
WHISTLE = A(ra=(-136, -40, -24), la=(-20, 0, 16), rf=TOG_R, lf=TOG_L, lean=2, gaze=(0, 8, 0), shrug=0.2, tyaw=-8)
clip("air_breath_amplify_release", "Breath of Wind amplify - the whistle to the lips, one long blow", [
    (0.0, INHALE, IOC),
    (0.25, WHISTLE, OQUAD),
    (0.35, WHISTLE.but(lean=6, head_fwd=1.0, shrug=-0.4, gaze=(4, 0, 0)), LIN),
    (0.8, WHISTLE.but(lean=8, head_fwd=1.2, shrug=-0.6, gaze=(6, 4, 0), sink=0.4), ISO),
    (1.2, NEUTRAL, None)], strike=0.35, offsets=EVEN)
clip("air_breath_twisting_release", "Breath of Wind twisting - head back, arms wide, the forward snap", [
    (0.0, INHALE, IQUART),
    (0.3, INHALE.but(ra=(-150, 24, 62), la=(-150, 24, 62), lean=-14, gaze=(-36, 0, 0), rise=0.5), OEXPO),
    (0.45, EXHALE.but(ra=(36, 0, 36), la=(36, 0, 36), lean=18, head_fwd=2.2, gaze=(18, 0, 0), sink=1.8,
                      rf=G(3.2, -1.0), lf=G(-3.0, 2.0)), LIN),
    (0.8, EXHALE.but(ra=(30, 0, 30), la=(30, 0, 30), lean=14, head_fwd=1.6, gaze=(12, 0, 0), sink=1.8,
                     rf=G(3.2, -1.0), lf=G(-3.0, 2.0)), IOC),
    (1.2, guard_settle(), ISO),
    (1.6, NEUTRAL, None)], strike=0.45)

# ==========================================================================================================
# 9  Directed Funnel: AA-6, one hand at each end of a horizontal spiral; returning wind = the circle race
# ==========================================================================================================
# AA-6 [S]: torso turned, lead (left) hand forward at chest height, the other drawn back near the hip
FUNNEL = A(tyaw=40, la=(-88, 40, 0), ra=(14, 0, 14), lf=G(-2.2, 2.8), ltoe=10, rf=G(2.8, -2.8), rtoe=-20,
           sink=1.5, lean=4, gaze=(2, -40, 0))
clip("air_funnel_windup", "Directed Funnel - the hands draw the spiral, one to each end (AA-6)", [
    (0.0, NEUTRAL, ISO),
    (0.4, NEUTRAL.but(tyaw=-16, ra=(-104, 26, 36), la=(-104, 26, 36), lf=D(-14, 10), rf=G(2.0, -0.6),
                      sink=0.8, hip=(0.6, 0), gaze=(-6, 16, 0)), IOC),
    (0.7, FUNNEL.but(tyaw=26, la=(-82, 36, 22), ra=(-44, -12, 0), sink=1.2), OSIN),
    (1.0, FUNNEL, None)])
clip("air_funnel_loop", "Directed Funnel - the wrists counter-rotate, the spiral held", cycle(0.0, [
    FUNNEL,
    FUNNEL.but(la=(-94, 40, 14), ra=(8, 0, 24), hip=(0.3, 0.2), sink=1.6),
    FUNNEL.but(la=(-88, 46, 0), ra=(20, 0, 14), sink=1.7, tyaw=44),
    FUNNEL.but(la=(-82, 40, -12), ra=(14, 0, 4), hip=(-0.3, -0.2), sink=1.6),
    FUNNEL], 0.3, [ISO]))
FIRE = A(tyaw=-10, la=(-92, 14, 0), ra=(-92, -6, 0), lean=10, lf=G(-2.2, 3.4), rf=G(2.8, -2.4), sink=1.4,
         hip=(0, 1.2), gaze=(-2, 10, 0))
clip("air_funnel_release", "Directed Funnel - draw back, both palms drive the spiral out", [
    (0.0, FUNNEL, ICUB),
    (0.2, FUNNEL.but(tyaw=48, la=(-72, 40, 0), ra=(24, 0, 18), sink=1.9, lean=-4, hip=(0, -0.8)), OEXPO),
    (0.35, FIRE, LIN),
    (0.6, FIRE.but(la=(-88, 14, 0), ra=(-88, -6, 0), lean=12), IOC),
    (1.0, guard_settle(), ISO),
    (1.5, NEUTRAL, None)], strike=0.35)
clip("air_funnel_aim_release", "Directed Funnel aim - the lead hand swings the mouth, the body pivots with it", [
    (0.0, FUNNEL, ISIN),
    (0.15, FUNNEL.but(tyaw=46, la=(-80, 30, 6), sink=1.7), OBACK),
    (0.3, FUNNEL.but(spin=-30, tyaw=30, la=(-98, 60, 0), ra=(4, 0, 20), lf=G(-2.6, 2.4), ltoe=30, gaze=(4, -20, 0)),
     LIN),
    (0.5, FUNNEL.but(spin=-30, tyaw=30, la=(-96, 58, 0), ra=(8, 0, 20), lf=G(-2.6, 2.4), ltoe=30, gaze=(4, -20, 0)),
     ISO),
    (1.0, NEUTRAL, None)], strike=0.3)
RACE = [A(lean=18, roll=8, ra=(40, 0, 16), la=(30, 0, 30), rf=G(1.6, 2.0), lf=D(36, 8), rtoe=-24, sink=1.2,
          gaze=(-12, -20, 0)),
        A(lean=18, roll=8, la=(40, 0, 16), ra=(30, 0, 30), lf=G(-1.6, 2.0), rf=D(36, 8), ltoe=24, sink=1.2,
          gaze=(-12, -20, 0))]
clip("air_funnel_returning_release", "Directed Funnel returning wind - race the circle, stop dead, arms up",
     [(0.0, FUNNEL, ICUB),
      (0.15, FUNNEL.but(sink=2.2, lean=16, tyaw=0, la=(-30, 10, 10), ra=(30, 0, 14), gaze=(-4, 0, 0)), LIN),
      (0.3, RACE[0].but(spin=-120), LIN),
      (0.45, RACE[1].but(spin=-240), LIN)]
     + wrap(0.6, RACE[0].but(spin=-360), LIN) + [
      (0.75, RACE[1].but(spin=-120), LIN),
      (0.9, RACE[0].but(spin=-240), LIN)]
     + wrap(1.05, RACE[1].but(spin=-360), OEXPO) + [
      (1.3, A(ra=(-170, 12, 14), la=(-170, 12, 14), rf=SW_R, lf=SW_L, sink=0.6, lean=-4, rise=0.3,
              gaze=(-18, 0, 0), shrug=0.8), IOC),
      (1.6, A(ra=(-164, 12, 18), la=(-164, 12, 18), rf=SW_R, lf=SW_L, sink=0.8, lean=-2, gaze=(-12, 0, 0),
              shrug=0.6), ISO),
      (2.0, NEUTRAL, None)], strike=0.3)

# ==========================================================================================================
# 10  Aircupressure: the stillest move - weight settled, only the wrist and two fingers twirl, then flick
# ==========================================================================================================
ACU = A(ra=(-80, -12, 0), la=(-46, -26, 0), tyaw=-8, rf=G(2.6, -0.8), lf=G(-2.2, 1.2), ltoe=10, sink=1.2,
        gaze=(6, 4, 0))
clip("air_acu_windup", "Aircupressure - settle the weight, the two fingers come up", [
    (0.0, NEUTRAL, ISO),
    (0.25, NEUTRAL.but(ra=(-40, -6, 6), la=(-26, -10, 6), sink=1.3, rf=G(2.6, -0.8), lf=G(-2.2, 1.2),
                       gaze=(10, 0, 0)), OCUB),
    (0.6, ACU, None)])
clip("air_acu_loop", "Aircupressure - the tight conical twirl of the wrist", cycle(0.0, [
    ACU,
    ACU.but(ra=(-84, -8, 5), sink=1.3, gaze=(7, 5, 0), tyaw=-10),
    ACU.but(ra=(-80, -3, 0), sink=1.25, hip=(0.2, 0)),
    ACU.but(ra=(-76, -8, -5), sink=1.3, gaze=(7, 3, 0), tyaw=-6),
    ACU], 0.15, [ISO]), offsets=EVEN)
FLICK = ACU.but(ra=(-96, -14, -2), tyaw=-14, lean=4, hip=(0, 0.6))
COCK = ACU.but(ra=(-68, -6, 6), tyaw=-2, lean=0)
clip("air_acu_release", "Aircupressure - cock, flick, flick, flick (the burst), settle", [
    (0.0, ACU, ISIN),
    (0.1, COCK, OEXPO),
    (0.2, FLICK, ISO),
    (0.3, COCK, OEXPO),
    (0.4, FLICK, ISO),
    (0.5, COCK, OEXPO),
    (0.6, FLICK.but(tyaw=-18, lean=6), IOC),
    (1.0, NEUTRAL, None)], strike=0.2, offsets=EVEN)
clip("air_acu_catch_release", "Aircupressure catch - open palm, absorb with a turn, redirect off the fingers", [
    (0.0, ACU, OCUB),
    (0.2, ACU.but(la=(-94, 6, 0), tyaw=16, ra=(-40, -10, 6), gaze=(0, -16, 0)), ISO),
    (0.4, ACU.but(spin=40, la=(-56, -16, 0), ra=(-60, -10, 6), sink=1.7, lean=-4, tyaw=10, gaze=(2, -10, 0)), IQUART),
    (0.55, ACU.but(spin=0, ra=(-96, -12, 0), la=(-30, 0, 10), tyaw=-20, lean=6, hip=(0, 0.6)), IOC),
    (0.85, guard_settle(), ISO),
    (1.2, NEUTRAL, None)], strike=0.2)

# ==========================================================================================================
# 11  Air Scooter: two hands circle at knee height, the hop; the adult standing ride, counter-rotating
# ==========================================================================================================
RIDE = A(rf=G(1.2, 0.6), lf=G(-1.2, -0.6), sink=1.0, lean=6, la=(34, 0, 26), ra=(-50, 30, 40), tyaw=14,
         roll=-3, gaze=(4, -14, 0))
clip("air_scooter_windup", "Air Scooter - crouch, palms circle at knee height, hop on", [
    (0.0, NEUTRAL, ISO),
    (0.3, A(rf=SW_R, lf=SW_L, sink=2.6, lean=26, ra=(-34, -22, 16), la=(-34, -22, 16), gaze=(32, 0, 0)), ISO),
    (0.55, A(rf=SW_R, lf=SW_L, sink=2.6, lean=24, ra=(-44, 18, 30), la=(-26, -26, 6), tyaw=10, gaze=(30, 0, 0)),
     OCIRC),
    (0.75, A(rf=D(-20, 6), lf=D(-14, 6), rise=4.0, lean=6, ra=(-50, 24, 50), la=(-40, 20, 50), gaze=(10, 0, 0)),
     IOC),
    (1.0, RIDE, None)], offsets=EVEN)
clip("air_scooter_loop", "Air Scooter - standing ride, the body counter-rotating against the ball", cycle(0.0, [
    RIDE,
    RIDE.but(tyaw=0, roll=0, hip=(0.4, 0), la=(28, 0, 30), ra=(-56, 34, 46), sink=1.2),
    RIDE.but(tyaw=-14, roll=3, la=(-50, 30, 40), ra=(34, 0, 26), gaze=(4, 14, 0)),
    RIDE.but(tyaw=0, roll=0, hip=(-0.4, 0), la=(-56, 34, 46), ra=(28, 0, 30), sink=1.2),
    RIDE], 0.3, [ISO]), offsets=EVEN, strike=0.05)
WHEEL = A(ra=(-80, -48, -4), la=(-80, -48, -4), lean=12, rf=G(1.6, 2.6), lf=D(30, 6), sink=1.2, gaze=(-8, 0, 0),
          tyaw=8)
clip("air_scooter_wheel_release", "Air Scooter wheel - arms crossed inside the sphere, running it on", cycle(0.0, [
    WHEEL,
    WHEEL.but(rf=G(1.4, 0.2), lf=D(-24, 6), sink=1.6, tyaw=0),
    WHEEL.but(lf=G(-1.6, 2.6), rf=D(30, 6), tyaw=-8),
    WHEEL.but(lf=G(-1.4, 0.2), rf=D(-24, 6), sink=1.6, tyaw=0),
    WHEEL], 0.3, [OSIN, ISIN]), offsets=EVEN, strike=0.15)

# ==========================================================================================================
# 12  Air Spout: feet together, arms spiralling down past the hips, turning slowly on the column's axis
# ==========================================================================================================
def spiral(phase_deg, spin=0.0):
    """Opposite-phase arm circles in the frontal plane, sweeping DOWN past the hips (AA-8 [S~] + spec)."""
    a = math.radians(phase_deg)
    b = a + math.pi
    return A(ra=(-50 - 34 * math.cos(a), 10 + 10 * math.sin(a), 44 + 30 * math.sin(a)),
             la=(-50 - 34 * math.cos(b), 10 + 10 * math.sin(b), 44 + 30 * math.sin(b)),
             rf=TOG_R, lf=TOG_L, sink=0.3, lean=-2, gaze=(-6 + 4 * math.cos(a), 0, 0), spin=spin, roll=2 * math.sin(a),
             tyaw=8 * math.sin(a))


SPOUT0 = spiral(0)
clip("air_spout_windup", "Air Spout - feet together, the arms lift overhead and begin spiralling down", [
    (0.0, NEUTRAL, ISO),
    (0.4, NEUTRAL.but(ra=(-160, 0, 20), la=(-160, 0, 20), rf=TOG_R, lf=TOG_L, rise=0.5, gaze=(-14, 0, 0),
                      shrug=0.6), IOC),
    (0.8, spiral(270).but(sink=0.6), OSIN),
    (1.1, SPOUT0, None)], offsets=EVEN)
clip("air_spout_loop", "Air Spout - continuous downward arm circles, the slow turn on the column", [
    (0.0, SPOUT0, LIN),
    (0.4, spiral(90, -72), LIN),
    (0.8, spiral(180, -144), LIN),
    (1.2, spiral(270, -216), LIN),
    (1.6, spiral(0, -288), LIN),
    (1.95, spiral(78.75, -351), STEP),
    (2.0, SPOUT0, None)], offsets=EVEN, strike=0.05)
BOARD = A(spin=-62, tyaw=0, rf=G(0.6, -3.4), lf=G(-0.4, 3.4), ltoe=10, rtoe=30, sink=1.8, ra=(-50, 0, 72),
          la=(-56, 0, 70), gaze=(-4, 52, 0), lean=4)
clip("air_spout_board_release", "Air Spout levitation - the surfer's stance, arms out, steering by weight", cycle(0.0, [
    BOARD,
    BOARD.but(roll=6, hip=(-0.6, 0.6), ra=(-40, 0, 80), la=(-70, 0, 60), sink=2.0, lean=8, tyaw=8),
    BOARD.but(roll=0, ra=(-54, 0, 70), la=(-52, 0, 72), sink=1.6),
    BOARD.but(roll=-6, hip=(0.6, -0.6), ra=(-70, 0, 60), la=(-40, 0, 80), sink=2.0, lean=0, tyaw=-8),
    BOARD], 0.4, [ISO]), offsets=EVEN, strike=0.1)
clip("air_spout_cloud_release", "Air Spout cloudbending - scoop the cloud, press it flat, smooth it round", [
    (0.0, SPOUT0, IOC),
    (0.3, A(ra=(-92, -22, 8), la=(-92, -22, 8), rf=SW_R, lf=SW_L, sink=0.8, gaze=(10, 0, 0)), OQUART),
    (0.5, A(ra=(-46, 30, 30), la=(-46, 30, 30), rf=SW_R, lf=SW_L, sink=2.2, lean=14, gaze=(30, 0, 0)), ISO),
    (0.8, A(spin=-120, ra=(-60, 60, 50), la=(-40, -20, 20), rf=SW_R, lf=SW_L, sink=1.8, lean=10, gaze=(26, 0, 0)), LIN),
    (1.1, A(spin=-260, ra=(-40, -20, 20), la=(-60, 60, 50), rf=SW_R, lf=SW_L, sink=1.8, lean=10, gaze=(26, 0, 0)),
     OSIN),
] + wrap(1.3, guard_settle().but(spin=-360), ISO) + [
    (1.6, NEUTRAL, None)], strike=0.5)

# ==========================================================================================================
# 13  Tornado: the gathering spin; the static vortex; AA-2 jumping horizontal roundhouse; the ride spin
# ==========================================================================================================
COIL_T = A(tyaw=34, ra=(-50, -40, 0), la=(-70, 40, 40), rf=G(2.6, -1.4), lf=G(-2.4, 1.6), ltoe=20, sink=2.2,
           lean=10, gaze=(4, -30, 0))
clip("air_tornado_windup", "Tornado - the gathering spin, arms sweeping wide then wrapping, coiled low", [
    (0.0, NEUTRAL, ISIN),
    (0.35, A(spin=-170, ra=(-70, 50, 60), la=(-70, 50, 60), rf=G(2.4, 0.4), lf=G(-2.4, -0.4), sink=1.0,
             gaze=(0, 0, 0)), LIN),
] + wrap(0.6, A(spin=-360, ra=(-60, -30, 10), la=(-60, -30, 10), rf=G(2.4, 0), lf=G(-2.4, 0), sink=1.8, lean=6,
                gaze=(6, 0, 0)), OCUB) + [
    (1.0, COIL_T, None)])
VORTEX = A(tyaw=24, ra=(-90, 50, 10), la=(-90, -10, 10), rf=G(2.6, -0.6), lf=G(-2.6, 0.6), sink=1.6, lean=4,
           gaze=(2, -16, 0))
clip("air_tornado_loop", "Tornado - the held vortex: the arms circle the body, stepping round", [
    (0.0, COIL_T, ISO),
    (0.3, VORTEX, ISO),
    (0.6, VORTEX.but(tyaw=-24, ra=(-90, -10, 10), la=(-90, 50, 10), rf=D(10, 18), sink=1.8, gaze=(2, 16, 0)), ISO),
    (0.9, VORTEX.but(tyaw=10, ra=(-80, 20, 20), la=(-80, 20, 20), rf=G(2.6, -1.4), lf=G(-2.4, 1.6), sink=2.0), ISO),
    (1.2, COIL_T, None)])
CHAMBER = A(rf=D(-50, 34), lf=D(-18, 6), rise=5.0, ra=(-60, 30, 30), la=(-60, 30, 30), lean=0, tyaw=-20,
            gaze=(0, 20, 0))
ROUNDHOUSE = A(rf=D(-14, 96), lf=D(-12, 4), rise=5.0, roll=18, ra=(-30, 40, 40), la=(-36, 30, 60), tyaw=-30,
               gaze=(0, 30, 0), spin=-80)
clip("air_tornado_release", "Tornado - crouch, jump, the airborne horizontal roundhouse (AA-2), land circling", [
    (0.0, COIL_T, ICUB),
    (0.2, COIL_T.but(sink=2.7, lean=16, spin=30, ra=(-30, -40, 0), la=(-40, -20, 0)), OCIRC),
    (0.45, CHAMBER, OQUART),
    (0.6, ROUNDHOUSE, LIN),
    (0.75, ROUNDHOUSE.but(spin=-200, rf=D(-14, 80), rise=3.5, roll=10), ISIN),
    (0.95, A(spin=-330, rf=G(2.6, 0.4), rtoe=30, lf=G(-2.4, -0.6), sink=2.2, lean=10, ra=(-60, 40, 50),
             la=(-70, 30, 30), gaze=(6, 0, 0)), OSIN),
] + wrap(1.2, guard_settle().but(spin=-360), ISO) + [
    (1.6, NEUTRAL, None)], strike=0.6)
SPIN_A = A(ra=(-12, 0, 66), la=(-12, 0, 66), rf=G(1.6, 0), lf=G(-1.6, 0), sink=0.6, rise=0.0, lean=-2,
           gaze=(-6, 0, 0))
clip("air_tornado_ride_release", "Tornado ride - the tight standing spin that lifts the feet", [
    (0.0, SPIN_A, LIN),
    (0.3, SPIN_A.but(spin=-120, ra=(-8, 0, 74), la=(-16, 0, 58), rf=D(-6, 6), lf=D(-4, 6), rise=0.6, tyaw=-12,
                     gaze=(-10, 0, 0)), LIN),
    (0.6, SPIN_A.but(spin=-240, ra=(-16, 0, 58), la=(-8, 0, 74), rf=D(-6, 6), lf=D(-4, 6), rise=0.6, tyaw=-12,
                     gaze=(-10, 0, 0)), LIN),
    (0.95, SPIN_A.but(spin=-360), STEP),
    (1.0, SPIN_A, None)], offsets=EVEN, strike=0.1)

# ==========================================================================================================
# 14  Air Blades: short, hard, STOPPED - knife-hand from a high guard, dropping on a diagonal, hips late
# ==========================================================================================================
HIGH = A(tyaw=24, ra=(-152, 6, 20), la=(-56, -24, 0), rf=G(2.6, -2.0), lf=G(-2.0, 2.4), sink=1.4, lean=2,
         gaze=(-4, -24, 0))
clip("air_blades_windup", "Air Blades - the knife-hand rises to the high guard", [
    (0.0, NEUTRAL, ICUB),
    (0.35, HIGH.but(ra=(-110, 10, 26), la=(-40, -20, 0), sink=0.8, tyaw=10), OQUART),
    (0.7, HIGH, None)], offsets=LATE_HIPS)
clip("air_blades_loop", "Air Blades - held high, the blade hand quivering still", [
    (0.0, HIGH, ISO),
    (0.5, HIGH.but(ra=(-156, 4, 18), sink=1.8, tyaw=28, hip=(0.5, -0.3), gaze=(-6, -28, 0)), ISO),
    (1.0, HIGH, None)], offsets=LATE_HIPS)
CUT = A(tyaw=-26, ra=(-46, -26, -8), la=(-30, 10, 16), rf=G(2.6, -2.0), lf=G(-2.0, 2.4), sink=1.8, lean=10,
        gaze=(10, 26, 0))
clip("air_blades_release", "Air Blades - drop the diagonal, STOP; the hips arrive a beat late; hold", [
    (0.0, HIGH, IEXPO),
    (0.15, CUT, STEP),
    (0.3, CUT, OEXPO),
    (0.4, CUT.but(tyaw=-34, sink=2.1, lean=12), STEP),
    (0.65, CUT.but(tyaw=-34, sink=2.1, lean=12), IOC),
    (1.0, NEUTRAL, None)], offsets=LATE_HIPS, strike=0.15)
REAP_A = A(tyaw=40, ra=(-100, 40, 10), la=(-90, -20, 0), rf=G(2.6, -2.0), lf=G(-2.4, 2.6), sink=1.8, lean=6,
           gaze=(0, -40, 0))
REAP_B = A(tyaw=-44, ra=(-86, -40, 0), la=(-96, 50, 10), rf=G(2.0, 2.4), rtoe=20, lf=G(-2.6, -2.0), sink=2.0,
           lean=8, gaze=(0, 44, 0))
clip("air_blades_staff_release", "Air Blades staff - the two-handed reaping arc, shaft edge-on, stopped", [
    (0.0, HIGH, ICUB),
    (0.2, REAP_A, IEXPO),
    (0.4, REAP_B, STEP),
    (0.65, REAP_B, IOC),
    (1.0, guard_settle(), ISO),
    (1.3, NEUTRAL, None)], offsets=LATE_HIPS, strike=0.4)

# ==========================================================================================================
# 15  Concussive Wake: THE circle walk, accelerating, palms up; full stop, double-palm thrust down the tangent
# ==========================================================================================================
WAKE = GUARD.but(tyaw=-58, la=(-96, 34, 22), ra=(-62, -40, 16), lean=10, roll=6, sink=1.6, gaze=(2, -6, 0))
WAKE_KOU = GUARD_KOU.but(tyaw=-60, la=(-98, 36, 24), ra=(-64, -40, 18), lean=10, roll=6, sink=1.6, gaze=(2, -6, 0))
clip("air_wake_circle_loop", "Concussive Wake - the Baguazhang circle run, torso in, palms up, two laps' steps", [
    (0.0, WAKE, ISO),
    (0.25, WAKE.but(hip=(-0.4, 1.6), rf=D(-26, 10), rtoe=-20, lf=G(-1.4, 0.6), sink=1.8), OSIN),
    (0.5, WAKE_KOU, ISO),
    (0.75, WAKE_KOU.but(hip=(0.2, 1.6), lf=D(-26, 10), ltoe=24, rf=G(1.4, 0.6), sink=1.8), OSIN),
    (1.0, WAKE.but(la=(-100, 30, 18), roll=7), ISO),
    (1.25, WAKE.but(hip=(-0.4, 1.6), rf=D(-26, 10), rtoe=-20, lf=G(-1.4, 0.6), sink=1.8, la=(-100, 30, 18)), OSIN),
    (1.5, WAKE_KOU.but(ra=(-60, -42, 14)), ISO),
    (1.75, WAKE_KOU.but(hip=(0.2, 1.6), lf=D(-26, 10), ltoe=24, rf=G(1.4, 0.6), sink=1.8), OSIN),
    (2.0, WAKE, None)])
THRUST = A(tyaw=0, ra=(-92, -8, 0), la=(-92, -8, 0), lean=12, lf=G(-2.2, 4.2), rf=G(2.8, -3.4), rtoe=-20, sink=1.6,
           hip=(0, 1.6), gaze=(-4, 0, 0))
clip("air_wake_release", "Concussive Wake - full stop, palms drawn to the ribs, double-palm thrust", [
    (0.0, WAKE, OCUB),
    (0.2, A(tyaw=-10, ra=(14, 0, 12), la=(14, 0, 12), lean=-6, rf=G(2.6, -1.4), lf=G(-2.2, 1.6), sink=2.4,
            hip=(0, -0.8), gaze=(0, 10, 0)), OEXPO),
    (0.35, THRUST, LIN),
    (0.6, THRUST.but(ra=(-90, -6, 0), la=(-90, -6, 0), lean=14), IOC),
    (1.0, guard_settle(), ISO),
    (1.6, NEUTRAL, None)], strike=0.35)
clip("air_wake_wide_release", "Concussive Wake wide - full stop, the double palm opens wide", [
    (0.0, WAKE, OCUB),
    (0.2, A(tyaw=-10, ra=(-40, -50, -10), la=(-40, -50, -10), lean=-4, rf=G(2.6, -1.4), lf=G(-2.2, 1.6), sink=2.4,
            hip=(0, -0.6), gaze=(4, 10, 0)), OEXPO),
    (0.35, THRUST.but(ra=(-86, 36, 30), la=(-86, 36, 30), rf=G(3.6, -1.8), lf=G(-3.4, 2.4), hip=(0, 0.6)), LIN),
    (0.6, THRUST.but(ra=(-82, 40, 34), la=(-82, 40, 34), rf=G(3.6, -1.8), lf=G(-3.4, 2.4), hip=(0, 0.6), lean=14),
     IOC),
    (1.0, guard_settle(), ISO),
    (1.6, NEUTRAL, None)], strike=0.35)

# ==========================================================================================================
# 16  Spiritual Projection: AA-10 / AA-11 seated cross-legged, fists together - then no motion at all
# ==========================================================================================================
SEATED = A(rf=D(-84, 40), lf=D(-84, 40), sink=10.0, ra=(-36, -32, -10), la=(-36, -32, -10), lean=0,
           gaze=(8, 0, 0))
clip("air_projection_windup", "Spiritual Projection - step together, fold down into the seat, fists meet", [
    (0.0, NEUTRAL, ISO),
    (0.4, NEUTRAL.but(rf=TOG_R, lf=TOG_L, ra=(-60, -30, 0), la=(-60, -30, 0), sink=0.4, gaze=(4, 0, 0)), IOC),
    (0.9, A(rf=D(-40, 30), lf=D(-40, 30), sink=6.0, ra=(-46, -24, 0), la=(-46, -24, 0), lean=10, tpitch=8,
            gaze=(14, 0, 0)),
     OSIN),
    (1.5, SEATED, None)], offsets=EVEN)
clip("air_projection_loop", "Spiritual Projection - the vacated body: no motion at all", [
    (0.0, SEATED, LIN),
    (2.4, SEATED, None)], offsets=EVEN, strike=0.05)

# ==========================================================================================================
# 17  Yangchen's suffocation [I]: no canon pose. A Bagua palm cupping and slowly closing, walking the circle
# ==========================================================================================================
CUP = GUARD.but(la=(-104, 30, 14), ra=(-80, -30, -10), gaze=(0, -10, 0), sink=1.6)
CUP_CLOSED = GUARD_KOU.but(la=(-100, 20, -16), ra=(-84, -40, -20), gaze=(-2, -8, 0), sink=1.6, lean=6)
clip("air_suffocation_release", "Yangchen's suffocation [I] - the cupping palm closes, circling the target", [
    (0.0, CUP, ISO),
    (0.5, CUP.but(hip=(-0.4, 1.6), rf=D(-28, 10), rtoe=-20, lf=G(-1.4, 0.6), la=(-102, 24, 0)), OSIN),
    (1.0, CUP_CLOSED, ISO),
    (1.5, CUP_CLOSED.but(hip=(0.2, 1.6), lf=D(-28, 10), ltoe=24, rf=G(1.4, 0.6), la=(-102, 26, 0)), OSIN),
    (2.0, CUP, None)], strike=0.25)

# ==========================================================================================================
# 18  Flight hover (R4B-POSES): AA-9 Zaheer hovering - feet together, knees soft, arms out and slightly down
# ==========================================================================================================
HOVER = A(ra=(-6, 0, 40), la=(-6, 0, 40), rf=D(-10, 2), lf=D(-6, 2), lean=2, gaze=(6, 0, 0))
clip("air_flight_hover", "Flight - AA-9 hovering: arms out and down, palms down, a slow drifting bob", [
    (0.0, HOVER, ISO),
    (0.6, HOVER.but(ra=(-10, 4, 44), la=(-2, -4, 36), roll=3, rise=0.4, rf=D(-12, 2), lf=D(-4, 2), tyaw=5), ISO),
    (1.2, HOVER.but(ra=(-4, 0, 42), la=(-4, 0, 42), rise=0.6, lean=4, gaze=(10, 0, 0)), ISO),
    (1.8, HOVER.but(ra=(-2, -4, 36), la=(-10, 4, 44), roll=-3, rise=0.4, rf=D(-6, 2), lf=D(-12, 2), tyaw=-5), ISO),
    (2.4, HOVER, None)], offsets=EVEN)


# ==========================================================================================================
# The roster table in AirClips.java is the oracle for names, lengths and loop flags
# ==========================================================================================================

def java_table():
    src = open(AIR_CLIPS_JAVA, encoding="utf-8").read()
    seconds = {m.group(1): float(m.group(2))
               for m in re.finditer(r'Map\.entry\("(air_[a-z_]+)",\s*([0-9.]+)f\)',
                                    re.search(r"SECONDS = Map\.ofEntries\((.*?)\);", src, re.S).group(1))}
    loop_block = re.search(r"LOOPING = Set\.of\((.*?)\);", src, re.S).group(1)
    looping = set(re.findall(r'"(air_[a-z_]+)"', loop_block))
    release = set()
    for m in re.finditer(r'put\("[a-z_]+",\s*"(air_[a-z_]+)",\s*"(air_[a-z_]+)",\s*"(air_[a-z_]+)"\)', src):
        release.add(m.group(3))
    return seconds, looping, release


SHIPPED_ELSEWHERE = {"air_glider_glide",   # 4A Task 11's clip: the glide pose reuses it
                     "air_leap_tuck", "air_leap_land", "air_scooter_sit", "air_wall_kick"}   # authored by gen_air_leap_clips.py


# ==========================================================================================================
# Writer
# ==========================================================================================================

def shifted_ticks(ticks, offset, end):
    pairs = [(0, ticks[0])]
    prev = ticks[0]
    for i in range(1, len(ticks) - 1):
        s = min(max(ticks[i] + offset, prev + 1), end - 1)
        if s <= prev:
            continue
        pairs.append((i, s))
        prev = s
    pairs.append((len(ticks) - 1, ticks[-1]))
    return pairs


def same(a, b):
    for k in a:
        for x, y in zip(a[k], b[k]):
            if abs(x - y) > 1e-6:
                return False
    return True


def build(name, spec, length, loop):
    keys = spec["keys"]
    end = int(round(length * 20))
    ticks = [int(round(t * 20)) for t, _, _ in keys]
    for t, (ts, _, _) in zip(ticks, keys):
        if abs(t / 20.0 - ts) > 1e-9:
            raise SystemExit("%s: key %.4f is not on a whole tick" % (name, ts))
    if ticks[0] != 0 or ticks[-1] != end:
        raise SystemExit("%s: keys run %s..%s, the clip is %s s" % (name, ticks[0], ticks[-1], length))
    if any(b <= a for a, b in zip(ticks, ticks[1:])):
        raise SystemExit("%s: key times must increase" % name)
    solved, worst_sink, worst_sole = [], 0.0, 0.0
    for t, pose, e in keys:
        if e is not None and e not in rig.EASES:
            raise SystemExit("%s: unknown ease %s" % (name, e))
        try:
            ch, info = solve(pose)
        except rig.SolveError as ex:
            raise SystemExit("%s at %.2f s: %s" % (name, t, ex))
        worst_sink = max([worst_sink] + list(info["sink"].values()))
        worst_sole = min(worst_sole, info["sole"])
        solved.append(ch)
    neutral, _ = solve(NEUTRAL)
    if loop and not same(solved[0], solved[-1]):
        raise SystemExit("%s: a loop must end where it starts" % name)
    if name.endswith("_windup") and not same(solved[0], neutral):
        raise SystemExit("%s: a windup starts on neutral" % name)
    if not loop and name.endswith("_release") and not same(solved[-1], neutral):
        raise SystemExit("%s: a one-shot release ends on neutral" % name)
    for ch in (solved[0], solved[-1]):
        if abs(ch[("body", "rotation")][1]) > 90.0:
            raise SystemExit("%s: a clip must start and end within a quarter turn of forward (cross-fades blend "
                             "angles linearly)" % name)
    bones = {}
    for bone in rig.BONE_ORDER:
        group = rig.GROUP_OF[bone]
        pairs = shifted_ticks(ticks, spec["offsets"][group], end)
        bones[bone] = {}
        for channel in rig.CHANNELS[bone]:
            kf = {}
            for idx, tick in pairs:
                entry = {"vector": [round(float(v), 3) + 0.0 for v in solved[idx][(bone, channel)]]}
                e = keys[idx][2]
                if idx != len(keys) - 1 and e is not None:
                    entry["easing"] = e
                kf[rig.tick_key(tick)] = entry
            bones[bone][channel] = kf
    data = {"format_version": "1.8.0",
            "animations": {name: {"animation_length": length, "loop": bool(loop), "bones": bones}},
            "geckolib_format_version": 2}
    return data, worst_sink, worst_sole


def write_strikes(strikes):
    """Rewrite the values of AirClips.STRIKES in place (names, order and comments untouched)."""
    src = open(AIR_CLIPS_JAVA, encoding="utf-8").read()
    m = re.search(r"STRIKES = Map\.ofEntries\((.*?)\);", src, re.S)
    block = m.group(1)
    seen = set()

    def sub(mm):
        seen.add(mm.group(1))
        return 'Map.entry("%s", %sf)' % (mm.group(1), repr(round(strikes[mm.group(1)], 2)))
    new_block = re.sub(r'Map\.entry\("(air_[a-z_]+)",\s*[0-9.]+f\)', sub, block)
    if seen != set(strikes):
        raise SystemExit("AirClips.STRIKES names differ from the generator's: %s" % sorted(seen ^ set(strikes)))
    src = src[:m.start(1)] + new_block + src[m.end(1):]
    with open(AIR_CLIPS_JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write(src)


def main(argv):
    check = "--check" in argv
    seconds, looping, release_slots = java_table()
    mine = set(seconds) - SHIPPED_ELSEWHERE
    if set(CLIPS) != mine:
        raise SystemExit("clip set differs from AirClips.SECONDS: missing %s, extra %s"
                         % (sorted(mine - set(CLIPS)), sorted(set(CLIPS) - mine)))
    want_strikes = release_slots - SHIPPED_ELSEWHERE - {"air_flight_hover"}
    if set(STRIKES) != want_strikes:
        raise SystemExit("strikes differ from the release slots: missing %s, extra %s"
                         % (sorted(want_strikes - set(STRIKES)), sorted(set(STRIKES) - want_strikes)))
    report = []
    for name, spec in CLIPS.items():
        length, loop = seconds[name], name in looping
        data, sink, sole = build(name, spec, length, loop)
        if sink > SINK_LIMIT_PX:
            raise SystemExit("%s: a planted foot sinks %.2f px (limit %.1f)" % (name, sink, SINK_LIMIT_PX))
        if sole < SOLE_LIMIT_PX and name not in ("air_projection_windup", "air_projection_loop"):
            raise SystemExit("%s: a lifted foot dips %.2f px into the floor (limit %.1f)" % (name, sole, SOLE_LIMIT_PX))
        s = STRIKES.get(name)
        if s is not None and not (0.0 < s <= 0.4 * length + 1e-9):
            raise SystemExit("%s: strike %.2f outside the clip" % (name, s))
        if s is not None and not loop and all(abs(t - s) > 1e-9 for t, _, _ in spec["keys"]):
            raise SystemExit("%s: strike %.2f is not one of the clip's keyframes" % (name, s))
        report.append((name, length, loop, sink, sole, s))
        if not check:
            with open(os.path.join(CLIP_DIR, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(data, f, indent=1)
                f.write("\n")
    if not check:
        write_strikes(STRIKES)
    print("%d air clips %s" % (len(CLIPS), "checked" if check else "written"))
    for name, length, loop, sink, sole, s in report:
        print("  %-34s %4.2f s %-4s sink %4.2f  sole %+5.2f  %s" % (
            name, length, "LOOP" if loop else "", sink, sole, ("strike %.2f" % s) if s is not None else ""))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
