"""Authoring script for every waterbending player clip (Phase 2, lane water-anim).

    python3 build_scripts/anim_preview/water_clips.py          # writes the JSON clips + prints the strike table
    python3 build_scripts/anim_preview/water_clips.py --check  # solve and validate only, write nothing

The JSON it writes under src/main/resources/assets/avatarbending/player_animation/water_*.json is what the game
loads; this file is the readable source of those numbers (JSON cannot carry comments). Poses are described in
water_rig.Pose terms (see that module for every sign), solved into playerAnimator channels, and written with
every bone (head, torso, both arms, both legs, body) keyed from t = 0.

Style (LANE_RULES "Quality bar", water spec section 2, pose reference section 1): Tai Chi - rooted, circular,
push-pull, the waist drives the hands. Every key of the base (legs + body) leads the arms by two ticks and the
torso by one ("the movement is rooted in the feet, directed by the waist, expressed in the hands"); the head
leads by one tick (the gaze goes first). Plantbending (Foggy Swamp) and bloodbending deliberately break the
style: no lead/lag, rigid back, linear/expo eases.

Clip contract (tested by WaterAnimationClipTest):
  * windup: neutral at t = 0 -> the family's READY pose at its end;
  * charge loop: starts and ends on READY (rotations equal modulo 360), loops;
  * every release: starts on READY, ends on neutral (all zero) at its length.
STRIKES below is copied by hand into WaterAnimations.java (the test checks it lands inside each release).
"""
import json
import math
import os
import sys

import water_rig as rig
from water_rig import Pose, NEUTRAL

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")

H = rig.HIP_R
NAT_R, NAT_L = ("g", H, 0.0), ("g", -H, 0.0)
SW_R, SW_L = ("g", 3.4, 0.0), ("g", -3.4, 0.0)              # shoulder width
WIDE_R, WIDE_L = ("g", 5.2, 0.0), ("g", -5.2, 0.0)          # horse stance
BOW_L_FRONT, BOW_R_BACK = ("g", -2.4, 4.8), ("g", 3.0, -4.2)  # left-lead bow stance
DEEP_L_FRONT, DEEP_R_BACK = ("g", -2.6, 6.0), ("g", 3.4, -5.0)

SINK_LIMIT_PX = 2.6   # a planted foot drawn below the floor: the implied bent knee; more reads as wading

TAI_CHI = {"base": -2, "torso": -1, "arms": 0, "head": -1}
RIGID = {"base": 0, "torso": 0, "arms": 0, "head": 0}

CLIPS = {}      # name -> dict(length, loop, keys, offsets, family, phase)
STRIKES = {}    # release clip name -> strike seconds (the beat the water leaves the palms)


def clip(name, length, keys, loop=False, offsets=None, strike=None):
    if name in CLIPS:
        raise SystemExit("duplicate clip " + name)
    CLIPS[name] = dict(length=length, loop=loop, keys=keys, offsets=offsets or TAI_CHI)
    if strike is not None:
        STRIKES[name] = strike


def base(name):
    """Clip base name for an ability id path: every water clip starts with 'water_'."""
    return name if name.startswith("water_") else "water_" + name


# ==========================================================================================================
# 1  Stream the Water - Beginning Posture (Ch'i Shih), WS-1
# ==========================================================================================================
B1_STAND = NEUTRAL.but(rf=SW_R, lf=SW_L, sink=0.3, head=(4, 0, 0))
B1_RISE = B1_STAND.but(ra=(-88, -4, 4), la=(-88, -4, 4), rise=0.0, sink=0.0, head=(-2, 0, 0), shrug=0.3)
READY1 = B1_STAND.but(ra=(-48, -8, 2), la=(-44, -10, 2), sink=1.0, head=(10, -4, 0), lean=3, hip=(-0.4, 0.3))
clip("water_stream_the_water_windup", 1.3, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.35, B1_STAND.but(ra=(-12, 0, 6), la=(-12, 0, 6)), "easeInOutSine"),
    (0.85, B1_RISE, "easeInOutCubic"),
    (1.3, READY1, None)])
clip("water_stream_the_water_charge_loop", 2.0, [
    (0.0, READY1, "easeInOutSine"),
    (0.5, READY1.but(ra=(-62, 6, 6), la=(-38, -16, 0), hip=(0.6, 0.4), head=(12, 6, 0), tyaw=6), "easeInOutSine"),
    (1.0, READY1.but(ra=(-50, -14, 0), la=(-56, -2, 6), sink=1.3, head=(12, 0, 0)), "easeInOutSine"),
    (1.5, READY1.but(ra=(-38, -14, 0), la=(-62, 6, 6), hip=(-1.2, 0.2), head=(12, -8, 0), tyaw=-6), "easeInOutSine"),
    (2.0, READY1, None)])
clip("water_stream_the_water_release", 1.5, [
    (0.0, READY1, "easeInOutSine"),
    (0.3, READY1.but(ra=(-30, -10, 4), la=(-30, -10, 4), hip=(0.0, -0.8), sink=1.4, head=(14, 0, 0)), "easeInOutCubic"),
    (0.65, READY1.but(ra=(-95, 22, 6), la=(-40, -18, 0), hip=(0.4, 1.4), tyaw=-12, lean=5, sink=0.6,
                      head=(0, 10, 0)), "easeInOutSine"),
    (1.0, READY1.but(ra=(-82, 16, 6), la=(-28, -10, 0), hip=(0.3, 0.8), tyaw=-8, lean=3, sink=0.4,
                     head=(2, 8, 0)), "easeInOutSine"),
    (1.5, NEUTRAL, None)], strike=0.65)
clip("water_stream_the_water_freeze_release", 1.3, [
    (0.0, READY1, "easeInOutSine"),
    (0.3, READY1.but(ra=(-78, 14, 8), la=(-78, 14, 8), hip=(0, -0.6), head=(4, 0, 0), shrug=0.4), "easeInOutCubic"),
    (0.55, READY1.but(ra=(-62, -24, 0), la=(-62, -24, 0), sink=1.6, lean=6, head=(16, 0, 0), shrug=-0.3), "easeOutSine"),
    (0.85, READY1.but(ra=(-55, -20, 0), la=(-55, -20, 0), sink=1.3, lean=4, head=(14, 0, 0)), "easeInOutSine"),
    (1.3, NEUTRAL, None)], strike=0.55)
clip("water_stream_the_water_return_release", 1.5, [
    (0.0, READY1, "easeInOutSine"),
    (0.35, READY1.but(ra=(-75, 10, 10), la=(-75, 10, 10), hip=(0, -0.6), sink=0.4, head=(0, 0, 0)), "easeInOutCubic"),
    (0.75, READY1.but(ra=(-28, 18, 14), la=(-28, 18, 14), hip=(0, 1.0), lean=12, sink=1.4, head=(26, 0, 0)), "easeInOutSine"),
    (1.05, READY1.but(ra=(-18, 12, 10), la=(-18, 12, 10), lean=8, sink=1.0, head=(20, 0, 0)), "easeInOutSine"),
    (1.5, NEUTRAL, None)], strike=0.75)

# ==========================================================================================================
# 2  Water Bullet - Grasp Sparrow's Tail, Push (An), WS-8
# ==========================================================================================================
READY2 = NEUTRAL.but(rf=BOW_R_BACK, lf=BOW_L_FRONT, hip=(0.2, -1.6), lean=-3, ra=(-30, -12, 4), la=(-34, -12, 4),
                     head=(4, 0, 0), tyaw=-6, sink=0.3)
clip("water_bullet_windup", 1.1, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.45, NEUTRAL.but(rf=BOW_R_BACK, lf=("d", -18, 4), hip=(0.6, -1.2), ra=(-60, 0, 6), la=(-60, 0, 6),
                       head=(0, 0, 0)), "easeInOutCubic"),
    (1.1, READY2, None)])
clip("water_bullet_charge_loop", 1.6, [
    (0.0, READY2, "easeInOutSine"),
    (0.8, READY2.but(hip=(1.0, -2.0), ra=(-22, -14, 4), la=(-26, -14, 4), lean=-5, sink=0.4, head=(6, 0, 0)), "easeInOutSine"),
    (1.6, READY2, None)])
PUSH = READY2.but(hip=(0.0, 2.2), lean=7, ra=(-86, -6, 0), la=(-88, -6, 0), head=(-2, 0, 0), tyaw=0, sink=0.0)
clip("water_bullet_release", 1.3, [
    (0.0, READY2, "easeInOutSine"),
    (0.3, READY2.but(hip=(0.2, -2.1), ra=(-16, -10, 6), la=(-18, -10, 6), lean=-6, sink=0.4, head=(6, 0, 0)), "easeInOutCubic"),
    (0.55, PUSH, "easeOutSine"),
    (0.8, PUSH.but(ra=(-80, -4, 0), la=(-82, -4, 0), hip=(0, 1.8)), "easeInOutSine"),
    (1.3, NEUTRAL, None)], strike=0.55)
clip("water_bullet_frozen_release", 1.2, [
    (0.0, READY2, "easeInOutSine"),
    (0.3, READY2.but(hip=(0.4, -2.1), tyaw=18, ra=(-10, 0, 8), la=(-60, -10, 0), lean=-5, head=(4, -6, 0)), "easeInOutCubic"),
    (0.5, READY2.but(hip=(0.0, 2.4), tyaw=-24, ra=(-92, -8, 0), la=(12, 0, 8), lean=8, head=(-2, 4, 0), sink=0), "easeOutBack"),
    (0.75, READY2.but(hip=(0.0, 2.0), tyaw=-18, ra=(-84, -6, 0), la=(8, 0, 8), lean=6, head=(0, 2, 0), sink=0), "easeInOutSine"),
    (1.2, NEUTRAL, None)], strike=0.5)
clip("water_bullet_snowball_release", 1.4, [
    (0.0, READY2, "easeInOutSine"),
    (0.3, READY2.but(hip=(0.2, 0.6), lean=18, ra=(-22, -6, 0), la=(-26, -6, 0), head=(26, 0, 0), sink=1.0), "easeInOutCubic"),
    (0.55, READY2.but(hip=(0.4, -1.6), lean=-6, tyaw=16, ra=(-165, 6, 10), la=(-70, 0, 4), head=(-10, 0, 0)), "easeInQuad"),
    (0.7, READY2.but(hip=(0.0, 1.8), lean=8, tyaw=-14, ra=(-62, -6, 4), la=(-30, 0, 4), head=(0, 0, 0), sink=0), "easeOutCubic"),
    (1.05, READY2.but(hip=(0.0, 1.0), lean=4, tyaw=-6, ra=(-48, -4, 4), la=(-26, 0, 4), head=(4, 0, 0), sink=0.2), "easeInOutSine"),
    (1.4, NEUTRAL, None)], strike=0.7)

# ==========================================================================================================
# 3  Water Whip - Single Whip (Tan Pien), WS-6; shift = water kick (WS-3 fig 8-9)
# ==========================================================================================================
READY3 = NEUTRAL.but(rf=BOW_R_BACK, lf=BOW_L_FRONT, hip=(0.4, -1.2), tyaw=24, ra=(32, 0, 30), la=(-150, 52, 30),
                     head=(-8, 10, 0), sink=0.4)
clip("water_whip_windup", 1.2, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.45, NEUTRAL.but(rf=BOW_R_BACK, lf=("d", -16, 6), hip=(0.6, -1.0), tyaw=12, ra=(10, 0, 18), la=(-60, 30, 30),
                       head=(0, -8, 0)), "easeInOutCubic"),
    (1.2, READY3, None)])
clip("water_whip_charge_loop", 1.8, [
    (0.0, READY3, "easeInOutSine"),
    (0.6, READY3.but(la=(-166, 40, 24), ra=(32, 0, 34), tyaw=30, hip=(0.4, -1.7), head=(-14, 14, 0)), "easeInOutSine"),
    (1.2, READY3.but(la=(24, 20, 34), ra=(-150, 40, 24), tyaw=-20, hip=(0.4, -0.8), head=(-4, -6, 0)), "easeInOutSine"),
    (1.8, READY3, None)])
WHIP = READY3.but(hip=(0.0, 2.2), tyaw=-30, la=(-90, 16, 2), ra=(-80, 164, 4), head=(0, -34, 0), sink=0.2)
# Fight feel (spec 1.1, Light class): the tap is a SNAP. The arm winds back for 3 ticks and the whip cracks on
# tick 6 (strike 0.3 s); the tip then runs the line at WaterWhipRules.TIP_SPEED, so the lash travels.
clip("water_whip_release", 1.2, [
    (0.0, READY3, "easeInOutSine"),
    (0.15, READY3.but(la=(-160, 30, 20), tyaw=34, hip=(0.5, -1.8), sink=0.6, head=(-14, 14, 0)), "easeOutCubic"),
    (0.3, WHIP, "easeInOutSine"),
    (0.5, WHIP.but(la=(-86, 22, 2), ra=(-78, 166, 4), tyaw=-34, head=(0, -38, 0)), "easeInOutSine"),
    (1.2, NEUTRAL, None)], strike=0.3)
# Full (held) whip: both arms lash in turn - the right arm overhead then down across the body (strike 0.3, the
# gather is the hold), the left arm low then up and out 0.3 s later; the torso turns about 30 degrees each way.
WHIP2 = WHIP.but(la=(-90, 16, 2), ra=(-80, 164, 4), tyaw=30, head=(0, 34, 0))
WHIP1 = WHIP.but(la=(-80, 164, 4), ra=(-90, 16, 2), tyaw=-30, head=(0, -34, 0))
clip("water_whip_full_release", 1.4, [
    (0.0, READY3, "easeInOutSine"),
    (0.15, READY3.but(la=(24, 0, 34), ra=(-172, 20, 16), tyaw=34, hip=(0.5, -1.9), sink=0.5, head=(-16, 16, 0)), "easeInOutCubic"),
    (0.3, WHIP1, "easeInOutSine"),
    (0.4, WHIP1.but(la=(40, -20, 24), ra=(-60, 10, 4), tyaw=-34, hip=(0.1, -1.2), sink=0.5), "easeInOutCubic"),
    (0.6, WHIP2, "easeInOutSine"),
    (0.8, WHIP2.but(la=(-84, 22, 2), ra=(-78, 166, 4), tyaw=34, head=(0, 38, 0)), "easeInOutSine"),
    (1.4, NEUTRAL, None)], strike=0.3)
HAUL = WHIP.but(hip=(0.2, -1.6), lean=-8, tyaw=10, la=(-20, 10, 8), ra=(-10, 10, 8), head=(-4, -6, 0), sink=0.8)
clip("water_whip_ice_release", 1.6, [
    (0.0, READY3, "easeInOutSine"),
    (0.25, READY3.but(la=(-160, 30, 20), tyaw=34, hip=(0.5, -1.8), sink=0.6, head=(-14, 14, 0)), "easeInOutCubic"),
    (0.5, WHIP, "easeInOutSine"),
    (0.7, WHIP.but(la=(-94, 30, 2), ra=(-86, 30, 2), tyaw=-10), "easeInOutCubic"),
    (1.05, HAUL, "easeInOutSine"),
    (1.6, NEUTRAL, None)], strike=0.5)
KICK_CHAMBER = READY3.but(rf=("d", -72, 6), lf=("g", -1.4, 1.4), hip=(-1.4, 0.8), lean=-6, tyaw=0,
                          ra=(-78, -34, 0), la=(-78, -34, 0), head=(2, 0, 0), sink=0.0)
clip("water_whip_kick_release", 1.5, [
    (0.0, READY3, "easeInOutSine"),
    (0.3, KICK_CHAMBER, "easeInOutCubic"),
    (0.55, KICK_CHAMBER.but(rf=("d", -104, 12), lean=-12, ra=(-96, 8, 0), la=(-118, 96, 10), head=(-4, 0, 0)), "easeOutSine"),
    (0.8, KICK_CHAMBER.but(rf=("d", -60, 8), lean=-6, ra=(-88, 10, 0), la=(-100, 80, 6), head=(0, 0, 0)), "easeInOutSine"),
    (1.05, NEUTRAL.but(rf=("g", 2.6, 4.0), lf=("g", -2.4, -3.0), hip=(0, 1.0), ra=(-60, 10, 0), la=(-40, 30, 6),
                       lean=3), "easeInOutSine"),
    (1.5, NEUTRAL, None)], strike=0.55)

# ==========================================================================================================
# 4  Water Shield - Grasp Sparrow's Tail, Ward-off Left (P'eng), WS-2
# ==========================================================================================================
BALL = NEUTRAL.but(rf=("g", 3.0, -3.4), lf=("g", -2.0, 3.0), hip=(0.6, -1.6), tyaw=12,
                   ra=(-78, -22, 0), la=(-34, -24, 0), head=(4, 6, 0), sink=0.4)
READY4 = NEUTRAL.but(rf=BOW_R_BACK, lf=BOW_L_FRONT, hip=(0.0, 1.6), tyaw=-16, ra=(8, 0, 10), la=(-98, -42, 0),
                     head=(0, -4, 0), sink=0.6)
clip("water_shield_windup", 1.3, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.55, BALL, "easeInOutSine"),
    (0.8, BALL.but(lf=("g", -2.4, 4.6), hip=(0.4, -0.6), la=(-70, -34, 0)), "easeInOutCubic"),
    (1.3, READY4, None)])
clip("water_shield_charge_loop", 2.0, [
    (0.0, READY4, "easeInOutSine"),
    (0.5, READY4.but(la=(-116, -24, 0), tyaw=-8, hip=(0.0, 0.6), head=(-4, -2, 0)), "easeInOutSine"),
    (1.0, READY4.but(la=(-92, -6, 4), tyaw=-24, hip=(-0.4, 1.0), head=(0, -10, 0), sink=0.8), "easeInOutSine"),
    (1.5, READY4.but(la=(-80, -32, 0), tyaw=-12, hip=(0.0, 1.9), head=(2, -4, 0)), "easeInOutSine"),
    (2.0, READY4, None)])
clip("water_shield_release", 1.3, [
    (0.0, READY4, "easeInOutSine"),
    (0.2, READY4.but(la=(-122, -26, 0), tyaw=-6, head=(-6, 0, 0)), "easeInOutCubic"),
    (0.45, READY4.but(la=(-70, 40, 18), ra=(-20, -10, 4), tyaw=-34, hip=(-0.4, 0.8), head=(2, -24, 0)), "easeOutSine"),
    (0.75, READY4.but(la=(-40, 30, 16), ra=(-10, 0, 6), tyaw=-20, hip=(0, 0.4), head=(4, -12, 0)), "easeInOutSine"),
    (1.3, NEUTRAL, None)], strike=0.45)
clip("water_shield_ice_wall_release", 1.5, [
    (0.0, READY4, "easeInOutSine"),
    (0.35, READY4.but(la=(-140, -6, 8), ra=(-130, -6, 8), tyaw=0, hip=(0, -0.6), lean=-4, head=(-10, 0, 0)), "easeInOutCubic"),
    (0.7, READY4.but(la=(-62, -8, 4), ra=(-62, -8, 4), tyaw=0, hip=(0, 2.1), lean=10, sink=0.8, head=(10, 0, 0)), "easeOutSine"),
    (1.0, READY4.but(la=(-56, -8, 4), ra=(-56, -8, 4), tyaw=0, hip=(0, 1.8), lean=8, sink=0.8, head=(8, 0, 0)), "easeInOutSine"),
    (1.5, NEUTRAL, None)], strike=0.7)
clip("water_shield_sphere_release", 1.7, [
    (0.0, READY4, "easeInOutSine"),
    (0.6, READY4.but(rf=WIDE_R, lf=WIDE_L, hip=(0, 0), tyaw=0, la=(-172, 0, 18), ra=(-172, 0, 18),
                     head=(-18, 0, 0)), "easeInOutSine"),
    (1.0, READY4.but(rf=WIDE_R, lf=WIDE_L, hip=(0, 0), tyaw=0, la=(-30, 0, 72), ra=(-30, 0, 72), sink=1.0,
                     head=(4, 0, 0)), "easeInOutCubic"),
    (1.25, READY4.but(rf=WIDE_R, lf=WIDE_L, hip=(0, 0), tyaw=0, la=(-14, 0, 56), ra=(-14, 0, 56), sink=1.2,
                      head=(6, 0, 0)), "easeInOutSine"),
    (1.7, NEUTRAL, None)], strike=1.0)

# ==========================================================================================================
# 5  Ice Claws - Hama's hip chamber and high guard (WA-4)
# ==========================================================================================================
CHAMBER5 = NEUTRAL.but(rf=SW_R, lf=SW_L, ra=(14, 0, 12), la=(14, 0, 12), head=(20, 0, 0), sink=0.8, lean=4)
READY5 = NEUTRAL.but(rf=("g", 3.0, -2.4), lf=("g", -2.4, 3.0), hip=(0.2, -0.4), ra=(-128, -18, 0), la=(-108, -14, 0),
                     tyaw=-8, head=(-2, 0, 0), sink=0.6)
clip("water_ice_claws_windup", 1.0, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.45, CHAMBER5, "easeOutBack"),
    (1.0, READY5, None)])
clip("water_ice_claws_release", 1.3, [
    (0.0, READY5, "easeInOutQuad"),
    (0.25, READY5.but(ra=(-100, -6, 4), la=(-90, -6, 4), tyaw=10, hip=(0.2, -1.6), lean=-3, sink=1.5,
                      head=(4, 14, 0)), "easeInOutSine"),     # circular chamber: sink, weight onto the back leg, gaze to the target
    (0.4, READY5.but(ra=(-152, 14, 6), tyaw=8, hip=(0.2, -1.0), head=(-4, 2, 0)), "easeInCubic"),
    (0.5, READY5.but(ra=(-58, -38, 0), la=(-120, -16, 0), tyaw=-24, hip=(0, 1.4), lean=6, head=(2, -4, 0)), "easeOutCubic"),
    (0.8, READY5.but(ra=(-50, -30, 0), la=(-64, -36, 0), tyaw=-4, hip=(0, 1.2), lean=4, head=(2, 0, 0)), "easeInOutSine"),
    (1.0, READY5.but(ra=(-96, -20, 0), la=(-90, -18, 0), tyaw=-4, hip=(0, 0.4), sink=0.6, head=(0, 0, 0)), "easeInOutSine"),
    (1.3, NEUTRAL, None)], strike=0.5)
clip("water_ice_claws_darts_release", 1.3, [
    (0.0, READY5, "easeInOutSine"),
    (0.25, READY5.but(ra=(-110, -30, 4), la=(-70, 10, 4), hip=(0.2, -1.2), tyaw=12, lean=-2, sink=1.3,
                      head=(2, 12, 0)), "easeInOutSine"),     # gather the water in a circle
    (0.4, READY5.but(ra=(-60, -20, 0), la=(-60, -20, 0), hip=(0, -1.4), lean=-4, tyaw=0, head=(0, 0, 0)), "easeInCubic"),
    (0.55, READY5.but(ra=(-94, -2, 0), la=(-94, -2, 0), hip=(0, 1.8), lean=6, tyaw=0, head=(-2, 0, 0)), "easeOutBack"),
    (0.8, READY5.but(ra=(-86, 0, 0), la=(-86, 0, 0), hip=(0, 1.2), lean=4, tyaw=0), "easeInOutSine"),
    (1.3, NEUTRAL, None)], strike=0.55)
clip("water_ice_claws_gauntlet_release", 2.2, [
    (0.0, READY5, "easeInOutSine"),
    (0.3, READY5.but(ra=(16, 0, 12), la=(-80, -20, 0), tyaw=14, head=(12, 6, 0), sink=1.0), "easeInOutCubic"),
    # the sheath forms: the fist rises into the guard, forward at chest height
    (0.6, READY5.but(ra=(-100, -34, 0), la=(-50, -10, 0), tyaw=-12, hip=(0, 0.8), head=(-4, -6, 0)), "easeOutBack"),
    (0.95, READY5.but(ra=(-82, -28, 0), la=(-58, -8, 0), tyaw=-8, hip=(0, 0.6), head=(-2, -4, 0)), "easeInOutSine"),
    (1.6, READY5.but(ra=(-84, -30, 0), la=(-56, -8, 0), tyaw=-8, hip=(0, 0.7), head=(-2, -4, 0)), "easeInOutSine"),
    (2.2, NEUTRAL, None)], strike=0.6)

# ==========================================================================================================
# 6  Water Cloak - both arms circle overhead and down (WA-3, WA-7/8)
# ==========================================================================================================
OVERHEAD6 = NEUTRAL.but(rf=SW_R, lf=SW_L, ra=(-172, 0, 16), la=(-172, 0, 16), head=(-20, 0, 0), lean=-4, shrug=0.6)
READY6 = NEUTRAL.but(rf=("g", 4.4, -2.0), lf=("g", -3.6, 2.6), hip=(0.2, -0.4), ra=(-58, -14, 14), la=(-74, -18, 12),
                     lean=6, head=(2, 0, 0), sink=1.0, tyaw=-6)
clip("water_cloak_windup", 1.5, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.6, OVERHEAD6, "easeInOutSine"),
    (1.05, OVERHEAD6.but(ra=(14, 0, 58), la=(14, 0, 58), head=(6, 0, 0), lean=8, sink=1.4, shrug=-0.4), "easeInOutCubic"),
    (1.5, READY6, None)])
clip("water_cloak_release", 1.4, [
    (0.0, READY6, "easeInOutSine"),
    (0.25, READY6.but(tyaw=18, ra=(-40, 20, 20), la=(-90, -30, 8), hip=(0.4, -0.8), head=(0, 8, 0)), "easeInOutCubic"),
    (0.5, READY6.but(tyaw=-22, ra=(-92, -30, 6), la=(-50, 20, 20), hip=(-0.2, 1.4), lean=8, head=(2, -10, 0)), "easeInOutSine"),
    (0.85, READY6.but(tyaw=-8, ra=(-70, -20, 10), la=(-64, -10, 12), hip=(0, 0.6), head=(2, -4, 0)), "easeInOutSine"),
    (1.4, NEUTRAL, None)], strike=0.5)
clip("water_cloak_octopus_release", 1.9, [
    (0.0, READY6, "easeInOutSine"),
    (0.6, READY6.but(rf=WIDE_R, lf=WIDE_L, hip=(0, -0.4), ra=(-30, 0, 84), la=(-30, 0, 84), lean=-6, tyaw=0,
                     head=(-12, 0, 0), sink=1.0), "easeOutSine"),
    (0.95, READY6.but(rf=WIDE_R, lf=WIDE_L, hip=(1.0, 0), ra=(-100, 30, 40), la=(-10, 0, 60), tyaw=22, head=(-4, 16, 0),
                      sink=1.2), "easeInOutSine"),
    (1.3, READY6.but(rf=WIDE_R, lf=WIDE_L, hip=(-1.0, 0), ra=(-10, 0, 60), la=(-100, 30, 40), tyaw=-22,
                     head=(-4, -16, 0), sink=1.2), "easeInOutSine"),
    (1.9, NEUTRAL, None)], strike=0.6)
clip("water_cloak_ice_spears_release", 1.3, [
    (0.0, READY6, "easeInOutSine"),
    (0.35, READY6.but(ra=(24, 0, 20), la=(24, 0, 20), hip=(0, -1.6), lean=-4, tyaw=0, head=(0, 0, 0), shrug=0.5), "easeInCubic"),
    (0.55, READY6.but(ra=(-98, -6, 4), la=(-98, -6, 4), hip=(0, 2.0), lean=10, tyaw=0, head=(-2, 0, 0)), "easeOutBack"),
    (0.8, READY6.but(ra=(-88, -4, 4), la=(-88, -4, 4), hip=(0, 1.6), lean=8, tyaw=0), "easeInOutSine"),
    (1.3, NEUTRAL, None)], strike=0.55)

# ==========================================================================================================
# 7  Ice Spear - Turn and Strike with Heel (Chuan Shen Teng Chiao), WS-3
# ==========================================================================================================
READY7 = NEUTRAL.but(rf=("d", -64, 4), lf=("g", -1.2, 0.6), hip=(-1.5, -0.2), lean=-5, tyaw=-6,
                     ra=(-82, -36, 0), la=(-82, -36, 0), head=(2, 0, 0))
clip("water_ice_spear_windup", 1.2, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.5, NEUTRAL.but(rf=("g", 3.0, -1.0), lf=("g", -1.6, 1.4), hip=(-0.6, 0), tyaw=24, ra=(-40, 30, 10),
                      la=(-50, -10, 0), head=(0, 12, 0), sink=0.6), "easeInOutCubic"),
    (1.2, READY7, None)])
clip("water_ice_spear_charge_loop", 1.6, [
    (0.0, READY7, "easeInOutSine"),
    (0.8, READY7.but(rf=("d", -74, 4), lean=-7, ra=(-86, -40, 0), la=(-86, -40, 0), head=(-3, 2, 0), shrug=0.3), "easeInOutSine"),
    (1.6, READY7, None)])
HEEL = READY7.but(rf=("d", -92, 8), lean=-11, tyaw=0, ra=(-92, 12, 0), la=(-126, 92, 10), head=(-2, 0, 0))
clip("water_ice_spear_release", 1.4, [
    (0.0, READY7, "easeInOutSine"),
    (0.2, READY7.but(rf=("d", -80, 2), lean=-4, ra=(-76, -44, 0), la=(-76, -44, 0)), "easeInCubic"),
    (0.4, HEEL, "easeInOutSine"),
    (0.65, HEEL.but(rf=("d", -86, 8), ra=(-90, 10, 0), la=(-120, 88, 10)), "easeInOutCubic"),
    (0.95, NEUTRAL.but(rf=("g", 2.4, 4.4), lf=("g", -2.2, -2.6), hip=(0, 1.2), ra=(-70, 6, 0), la=(-60, 50, 8),
                       lean=3, sink=0.4), "easeInOutSine"),
    (1.4, NEUTRAL, None)], strike=0.4)
clip("water_ice_spear_discs_release", 1.4, [
    (0.0, READY7, "easeInOutSine"),
    (0.45, NEUTRAL.but(rf=WIDE_R, lf=WIDE_L, ra=(-90, 76, 0), la=(-90, 76, 0), sink=0.8, head=(0, 0, 0)), "easeOutCubic"),
    (0.75, NEUTRAL.but(rf=WIDE_R, lf=WIDE_L, ra=(-86, 84, 4), la=(-86, 84, 4), sink=1.0), "easeInOutSine"),
    (1.4, NEUTRAL, None)], strike=0.45)
clip("water_ice_spear_anchor_release", 1.4, [
    (0.0, READY7, "easeInOutSine"),
    (0.25, READY7.but(rf=("d", -80, 4), ra=(-120, -10, 4), la=(-120, -10, 4), lean=-8, head=(-6, 0, 0), shrug=0.5), "easeInCubic"),
    (0.5, NEUTRAL.but(rf=("g", 3.6, 1.0), lf=("g", -2.6, 0.4), ra=(-34, -10, 0), la=(-34, -10, 0), lean=16, sink=1.2,
                      head=(24, 0, 0)), "easeOutSine"),
    (0.8, NEUTRAL.but(rf=("g", 3.6, 1.0), lf=("g", -2.6, 0.4), ra=(-30, -8, 0), la=(-30, -8, 0), lean=12, sink=1.0,
                      head=(18, 0, 0)), "easeInOutSine"),
    (1.4, NEUTRAL, None)], strike=0.5)

# ==========================================================================================================
# 8  Ice Prison - Brush Left Knee and Twist Step (Tso Lou Hsi Yao Pu), WS-5
# ==========================================================================================================
READY8 = NEUTRAL.but(rf=BOW_R_BACK, lf=("g", -2.2, 4.0), hip=(0.6, -1.4), tyaw=24, ra=(-148, 26, 10),
                     la=(-70, -34, 0), head=(0, 6, 0), sink=0.6)
clip("water_ice_prison_windup", 1.2, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.5, NEUTRAL.but(rf=("g", 2.8, -2.0), lf=("d", -20, 4), hip=(0.8, -0.8), tyaw=14, ra=(-40, 40, 20),
                      la=(-60, -10, 0), head=(2, 10, 0)), "easeInOutCubic"),
    (1.2, READY8, None)])
clip("water_ice_prison_charge_loop", 1.8, [
    (0.0, READY8, "easeInOutSine"),
    (0.9, READY8.but(ra=(-160, 18, 14), la=(-80, -24, 0), tyaw=30, hip=(0.6, -1.9), sink=0.9, head=(-4, 8, 0)), "easeInOutSine"),
    (1.8, READY8, None)])
BRUSH = READY8.but(lf=DEEP_L_FRONT, rf=DEEP_R_BACK, la=(-14, 30, 14), ra=(-104, -6, 0), tyaw=-14, hip=(0.0, 2.4),
                   lean=6, head=(10, 0, 0), sink=0.4)
clip("water_ice_prison_release", 1.6, [
    (0.0, READY8, "easeInOutSine"),
    (0.3, READY8.but(lf=DEEP_L_FRONT, rf=DEEP_R_BACK, la=(-30, -30, 0), ra=(-152, 16, 8), lean=12, head=(22, 0, 0),
                     hip=(0.4, 0.2)), "easeInOutCubic"),
    (0.5, BRUSH.but(ra=(-130, 4, 4), head=(18, 0, 0)), "easeOutSine"),
    (0.7, BRUSH, "easeInOutSine"),
    (1.0, BRUSH.but(ra=(-96, -4, 0), la=(-6, 26, 12), hip=(0, 2.0)), "easeInOutSine"),
    (1.6, NEUTRAL, None)], strike=0.5)
clip("water_ice_prison_encase_release", 1.9, [
    (0.0, READY8, "easeInOutSine"),
    (0.3, READY8.but(lf=DEEP_L_FRONT, rf=DEEP_R_BACK, la=(-30, -30, 0), ra=(-152, 16, 8), lean=12, head=(22, 0, 0),
                     hip=(0.4, 0.2)), "easeInOutCubic"),
    (0.6, BRUSH, "easeInOutSine"),
    (0.95, BRUSH.but(ra=(-112, 30, 10), la=(-112, 30, 10), tyaw=0, lean=2, head=(-4, 0, 0)), "easeInOutCubic"),
    (1.2, BRUSH.but(ra=(-74, -16, 0), la=(-74, -16, 0), tyaw=0, lean=8, sink=0.4, hip=(0, 2.0), head=(8, 0, 0)), "easeOutSine"),
    (1.9, NEUTRAL, None)], strike=1.2)
clip("water_ice_prison_line_release", 1.7, [
    (0.0, READY8, "easeInOutSine"),
    (0.35, READY8.but(rf=WIDE_R, lf=WIDE_L, hip=(1.6, 0), tyaw=34, ra=(-40, 70, 10), la=(-30, -40, 0), lean=14,
                      head=(16, 20, 0), sink=0.8), "easeInOutSine"),
    (0.75, READY8.but(rf=WIDE_R, lf=WIDE_L, hip=(-1.6, 0.4), tyaw=-30, ra=(-40, -60, 0), la=(-36, 50, 10), lean=16,
                      head=(18, -16, 0), sink=0.8), "easeInOutSine"),
    (1.05, READY8.but(rf=WIDE_R, lf=WIDE_L, hip=(-1.0, 0.4), tyaw=-20, ra=(-34, -50, 0), la=(-30, 40, 10), lean=10,
                      head=(12, -10, 0), sink=0.6), "easeInOutSine"),
    (1.7, NEUTRAL, None)], strike=0.75)

# ==========================================================================================================
# 9  Ice Sled - Squatting Whip (Tan Pien Hsia Shih), WS-4
# ==========================================================================================================
SQUAT = NEUTRAL.but(lf=("g", -2.6, 6.6), rf=("g", 8.0, -3.4), hip=(1.4, -1.2), lean=24, tyaw=12,
                    ra=(50, 20, 75), la=(-60, -10, 0), head=(4, -10, 0), sink=0.2)
clip("water_ice_sled_windup", 1.3, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.5, NEUTRAL.but(rf=BOW_R_BACK, lf=BOW_L_FRONT, hip=(0.4, 0.4), tyaw=-10, ra=(-80, 100, 4), la=(-88, 40, 2),
                      head=(0, -14, 0)), "easeInOutSine"),
    (1.3, SQUAT, None)])
RIDE = NEUTRAL.but(lf=("g", -1.8, 4.2), rf=("g", 2.4, -4.2), hip=(0, 0), lean=6, tyaw=-30, ra=(-40, 60, 20),
                   la=(-48, 50, 14), head=(0, -24, 0), body_yaw=0, sink=1.2)
# The ride itself is the Squatting Whip held low on the board: a deep crouch along the rear leg, the lead hand skimming
# forward, the rear arm out for balance (the sled lasts far longer than the whip, so the crouch is held, swaying).
RIDE_LOW = SQUAT.but(lf=("g", -2.4, 7.0), rf=("g", 8.0, -3.8), sink=0.6, lean=30, tyaw=14, ra=(20, 40, 55),
                     la=(-62, 12, 18), head=(8, -12, 0))
clip("water_ice_sled_release", 2.0, [
    (0.0, SQUAT, "easeInOutSine"),
    (0.45, SQUAT.but(la=(-78, -4, 0), hip=(1.2, 0.2), head=(8, -6, 0)), "easeInOutCubic"),
    (0.9, RIDE_LOW, "easeInOutSine"),
    (2.0, NEUTRAL, None)], strike=0.45, offsets=RIGID)
# While the sled carries the caster the client chains this loop after the release (AirborneHold, ridden mode): the same
# low crouch, swaying with the lane, and the land clip stands up when the sled ends. Not catalog clips (no water_ prefix).
RIDE_SWAY_A = RIDE_LOW.but(lean=34, sink=0.8, la=(-70, 8, 14), ra=(30, 44, 60), hip=(0.4, 0.2))
RIDE_SWAY_B = RIDE_LOW.but(lean=28, sink=0.6, ra=(14, 36, 50), la=(-58, 16, 22), hip=(-0.4, 0.0))
clip("ice_sled_ride_hold", 1.6, [
    (0.0, RIDE_LOW, "easeInOutSine"),
    (0.4, RIDE_SWAY_A, "easeInOutSine"),
    (1.0, RIDE_SWAY_B, "easeInOutSine"),
    (1.6, RIDE_LOW, None)], loop=True, offsets=RIGID)
clip("ice_sled_ride_land", 0.6, [
    (0.0, RIDE_LOW, "easeInOutSine"),
    (0.6, NEUTRAL, None)], offsets=RIGID)
clip("water_ice_sled_ramp_release", 1.5, [
    (0.0, SQUAT, "easeInOutSine"),
    (0.3, SQUAT.but(la=(-20, -10, 0), ra=(-20, -10, 0), lean=26, head=(14, 0, 0)), "easeInOutCubic"),
    (0.7, NEUTRAL.but(lf=BOW_L_FRONT, rf=BOW_R_BACK, hip=(0, 1.4), ra=(-150, -6, 8), la=(-150, -6, 8), lean=-4,
                      head=(-18, 0, 0)), "easeOutSine"),
    (1.0, NEUTRAL.but(lf=BOW_L_FRONT, rf=BOW_R_BACK, hip=(0, 1.0), ra=(-140, -4, 8), la=(-140, -4, 8), lean=-2,
                      head=(-14, 0, 0)), "easeInOutSine"),
    (1.5, NEUTRAL, None)], strike=0.7)
clip("water_ice_sled_mist_step_release", 1.4, [
    (0.0, SQUAT, "easeInOutSine"),
    (0.3, NEUTRAL.but(rf=("d", -44, 2), lf=("g", -1.4, 0.6), hip=(-1.0, 0.6), ra=(-30, 0, 34), la=(-30, 0, 34),
                      head=(4, 0, 0)), "easeInOutSine"),
    (0.55, NEUTRAL.but(rf=("g", 2.4, 3.0), lf=("g", -2.0, -1.0), hip=(0.4, 1.4), ra=(-26, 0, 30), la=(-26, 0, 30)), "easeInOutSine"),
    (0.8, NEUTRAL.but(lf=("d", -44, 2), rf=("g", 1.6, 2.4), hip=(1.2, 2.0), ra=(-30, 0, 34), la=(-30, 0, 34),
                      head=(4, 0, 0)), "easeInOutSine"),
    (1.05, NEUTRAL.but(rf=("g", 2.2, 1.6), lf=("g", -2.2, 1.2), hip=(0, 1.2), ra=(-20, 0, 24), la=(-20, 0, 24)), "easeInOutSine"),
    (1.4, NEUTRAL, None)], strike=0.3)

# ==========================================================================================================
# 10 Ice Breath - zero arm motion: inhale, chin tuck, held beat, exhale with the head driving forward
# ==========================================================================================================
ARMS0 = dict(ra=(0, 0, 0), la=(0, 0, 0))
READY10 = NEUTRAL.but(rf=SW_R, lf=SW_L, head=(16, 0, 0), lean=-4, shrug=-0.6, sink=0.6, head_up=-0.3, **ARMS0)
clip("water_ice_breath_windup", 1.3, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.6, NEUTRAL.but(rf=SW_R, lf=SW_L, head=(-10, 0, 0), lean=-7, shrug=0.7, hip=(0, -0.6), **ARMS0), "easeInOutSine"),
    (1.3, READY10, None)])
clip("water_ice_breath_charge_loop", 1.6, [
    (0.0, READY10, "easeInOutSine"),
    (0.8, READY10.but(head=(13, 0, 0), lean=-5, shrug=-0.4, sink=0.8, hip=(0, -0.6)), "easeInOutSine"),
    (1.6, READY10, None)])
EXHALE = READY10.but(head=(0, 0, 0), head_fwd=1.6, lean=12, shrug=-0.8, hip=(0, 1.0), sink=0.8)
clip("water_ice_breath_release", 1.7, [
    (0.0, READY10, "easeInOutSine"),
    (0.25, READY10.but(lean=-6, head=(18, 0, 0), shrug=-0.7), "easeInCubic"),
    (0.55, EXHALE, "easeOutSine"),
    (1.15, EXHALE.but(lean=16, head=(4, 0, 0), head_fwd=1.8, hip=(0, 1.4)), "easeInOutSine"),
    (1.7, NEUTRAL, None)], strike=0.55)
clip("water_ice_breath_steam_release", 1.6, [
    (0.0, READY10, "easeInOutSine"),
    (0.25, READY10.but(lean=-7, head=(20, 0, 0)), "easeInCubic"),
    (0.6, EXHALE.but(lean=20, head=(14, 0, 0), sink=1.6, head_fwd=1.2), "easeOutSine"),
    (1.05, EXHALE.but(lean=18, head=(18, 0, 0), sink=1.6, head_fwd=1.0), "easeInOutSine"),
    (1.6, NEUTRAL, None)], strike=0.6)
clip("water_ice_breath_condense_release", 1.7, [
    (0.0, READY10, "easeInOutSine"),
    (0.8, READY10.but(lean=-9, head=(-18, 0, 0), shrug=0.8, sink=0.0, hip=(0, -0.8)), "easeInOutSine"),
    (1.1, READY10.but(lean=-8, head=(-14, 0, 0), shrug=0.6, sink=0.0, hip=(0, -0.6)), "easeInOutSine"),
    (1.7, NEUTRAL, None)], strike=0.8)

# ==========================================================================================================
# 11 Water Spout - opposite-phase vertical arm circles, hips rotating beneath
# ==========================================================================================================
READY11 = NEUTRAL.but(rf=WIDE_R, lf=WIDE_L, ra=(-150, 0, 6), la=(-20, 0, 6), tyaw=14, head=(-12, 8, 0), sink=0.8)
SPOUT_A = READY11
SPOUT_B = READY11.but(ra=(-90, 0, 26), la=(-90, -16, 0), tyaw=0, hip=(0.8, 0), head=(-4, 0, 0))
SPOUT_C = READY11.but(ra=(-20, 0, 6), la=(-150, 0, 6), tyaw=-14, head=(-12, -8, 0))
SPOUT_D = READY11.but(ra=(-90, -16, 0), la=(-90, 0, 26), tyaw=0, hip=(-0.8, 0), head=(-4, 0, 0))
clip("water_spout_windup", 1.2, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.5, SPOUT_D.but(ra=(-60, -10, 4), la=(-60, 0, 14)), "easeInOutSine"),
    (1.2, READY11, None)])
clip("water_spout_charge_loop", 2.0, [
    (0.0, SPOUT_A, "easeInOutSine"),
    (0.5, SPOUT_B, "easeInOutSine"),
    (1.0, SPOUT_C, "easeInOutSine"),
    (1.5, SPOUT_D, "easeInOutSine"),
    (2.0, SPOUT_A, None)])
clip("water_spout_release", 1.8, [
    (0.0, SPOUT_A, "easeInOutSine"),
    (0.4, SPOUT_B, "easeInOutSine"),
    (0.8, READY11.but(ra=(-168, 0, 14), la=(-168, 0, 14), tyaw=0, sink=0.0, rise=0.0, head=(-20, 0, 0), shrug=0.6), "easeInOutCubic"),
    (1.2, READY11.but(ra=(-150, 0, 30), la=(-150, 0, 30), tyaw=0, head=(-14, 0, 0)), "easeInOutSine"),
    (1.8, NEUTRAL, None)], strike=0.8)
clip("water_spout_drill_release", 1.5, [
    (0.0, SPOUT_A, "easeInOutSine"),
    (0.3, SPOUT_B.but(hip=(0, -1.4), lean=-4), "easeInOutCubic"),
    (0.55, READY11.but(rf=("g", 4.0, -3.0), lf=("g", -3.0, 3.6), ra=(-92, -8, 0), la=(-92, -8, 0), tyaw=-10, hip=(0, 2.2),
                       lean=8, head=(0, 0, 0)), "easeOutBack"),
    (0.8, READY11.but(rf=("g", 4.0, -3.0), lf=("g", -3.0, 3.6), ra=(-88, -12, 30), la=(-88, -12, 30), tyaw=8,
                      hip=(0, 2.0), lean=8, head=(0, 0, 0)), "easeInOutSine"),
    (1.05, READY11.but(rf=("g", 4.0, -3.0), lf=("g", -3.0, 3.6), ra=(-86, -8, 0), la=(-86, -8, 0), tyaw=-6,
                       hip=(0, 1.6), lean=6, head=(0, 0, 0)), "easeInOutSine"),
    (1.5, NEUTRAL, None)], strike=0.55)
clip("water_spout_maelstrom_release", 2.1, [
    (0.0, SPOUT_A, "easeInOutSine"),
    (0.4, READY11.but(ra=(-50, 60, 10), la=(-50, -40, 0), tyaw=30, lean=14, hip=(1.2, 0), sink=1.4, head=(10, 24, 0)), "easeInOutSine"),
    (0.8, READY11.but(ra=(-50, -40, 0), la=(-50, 60, 10), tyaw=-30, lean=14, hip=(-1.2, 0), sink=1.4, head=(10, -24, 0)), "easeInOutSine"),
    (1.2, READY11.but(ra=(-50, 60, 10), la=(-50, -40, 0), tyaw=30, lean=14, hip=(1.2, 0), sink=1.4, head=(10, 24, 0)), "easeInOutSine"),
    (1.55, READY11.but(ra=(-40, 0, 10), la=(-40, 0, 10), tyaw=0, lean=10, sink=1.0, head=(8, 0, 0)), "easeInOutSine"),
    (2.1, NEUTRAL, None)], strike=0.8)

# ==========================================================================================================
# 12 Water Rings - horizontal circles at three heights, the torso spiralling between them
# ==========================================================================================================
READY12 = NEUTRAL.but(rf=SW_R, lf=SW_L, ra=(-88, 44, 0), la=(-88, -24, 0), tyaw=20, head=(0, 14, 0), sink=0.8)
clip("water_rings_windup", 1.3, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.45, NEUTRAL.but(rf=SW_R, lf=SW_L, ra=(-36, -30, 0), la=(-36, 56, 0), tyaw=-22, head=(8, -12, 0), sink=0.6), "easeInOutSine"),
    (0.9, NEUTRAL.but(rf=SW_R, lf=SW_L, ra=(-62, 10, 0), la=(-62, 20, 0), tyaw=0, head=(4, 0, 0), sink=0.7), "easeInOutSine"),
    (1.3, READY12, None)])
WAIST12 = READY12.but(ra=(-38, -34, 0), la=(-38, 60, 0), tyaw=-26, hip=(-1.0, 0), head=(10, -16, 0), sink=1.2)
CHEST12 = READY12.but(ra=(-90, 56, 0), la=(-90, -30, 0), tyaw=24, hip=(1.0, 0), head=(0, 16, 0))
HIGH12 = READY12.but(ra=(-160, -10, 20), la=(-160, -10, 20), tyaw=-12, hip=(0, 0), head=(-18, -6, 0), sink=0.2, shrug=0.5)
clip("water_rings_release", 1.9, [
    (0.0, READY12, "easeInOutSine"),
    (0.4, WAIST12, "easeInOutSine"),
    (0.8, CHEST12, "easeInOutSine"),
    (1.2, HIGH12, "easeInOutCubic"),
    (1.9, NEUTRAL, None)], strike=0.8)
# Pakku's snare ring (round-2 item 01): a HOLD aimed at a foe. Both hands circle round each other in front of the
# chest like winding a reel (each hand on its own vertical circle, half a turn apart), the weight rocking side to
# side; at the strike beat both palms push out at the target; the winding goes on while the ring holds.
# Hand circle as (pitch, inward yaw): top A, inner-down B, bottom C, outer-up D. Right arm yaw = -inward, left = +inward.
def REEL(ra, la, tyaw, hip):
    return READY12.but(ra=(ra[0], -ra[1], 0), la=(la[0], la[1], 0), tyaw=tyaw, hip=hip, head=(4, 0, 0), sink=1.0)
REEL_A, REEL_B, REEL_C, REEL_D = (-105, 5), (-80, 28), (-58, 8), (-82, -14)
SNARE1 = REEL(REEL_A, REEL_C, 12, (0.8, 0))
SNARE2 = REEL(REEL_B, REEL_D, -10, (-0.8, 0))
SNARE3 = REEL(REEL_C, REEL_A, 12, (0.8, 0))
SNARE4 = REEL(REEL_D, REEL_B, -10, (-0.8, 0))
clip("water_rings_snare_release", 1.9, [
    (0.0, READY12, "easeInOutSine"),
    (0.2, SNARE1, "easeInOutSine"),
    (0.4, SNARE2, "easeInOutSine"),
    (0.6, SNARE3, "easeInOutSine"),
    (0.8, READY12.but(ra=(-92, 4, 0), la=(-92, -4, 0), tyaw=0, hip=(0, 0), head=(2, 0, 0), sink=1.3, lean=6), "easeInOutSine"),
    (1.0, SNARE4, "easeInOutSine"),
    (1.2, SNARE1, "easeInOutSine"),
    (1.4, SNARE2, "easeInOutSine"),
    (1.9, NEUTRAL, None)], strike=0.8)
clip("water_rings_razor_release", 1.4, [
    (0.0, READY12, "easeInOutSine"),
    (0.3, READY12.but(tyaw=34, ra=(-90, 60, 0), la=(-90, -20, 0), hip=(1.0, -0.6), head=(0, 20, 0)), "easeInCubic"),
    (0.5, READY12.but(tyaw=-34, ra=(-90, -30, 0), la=(-90, 70, 0), hip=(-1.0, 1.0), head=(0, -20, 0), lean=4), "easeOutCubic"),
    (0.8, READY12.but(tyaw=-24, ra=(-84, -20, 0), la=(-84, 56, 0), hip=(-0.6, 0.6), head=(2, -12, 0)), "easeInOutSine"),
    (1.4, NEUTRAL, None)], strike=0.5)
clip("water_rings_suspend_rain_release", 2.3, [
    (0.0, READY12, "easeInOutSine"),
    (0.8, READY12.but(ra=(-168, 0, 26), la=(-168, 0, 26), tyaw=0, head=(-22, 0, 0), sink=0.0, shrug=0.6), "easeInOutSine"),
    (1.2, READY12.but(ra=(-120, 0, 70), la=(-120, 0, 70), tyaw=0, head=(-16, 0, 0), sink=0.6, shrug=0.4), "easeOutSine"),
    (1.6, READY12.but(ra=(-118, 0, 72), la=(-118, 0, 72), tyaw=0, head=(-15, 0, 0), sink=0.7, shrug=0.4), "easeInOutSine"),
    (2.3, NEUTRAL, None)], strike=1.2)

# ==========================================================================================================
# 13 Phase Change - L: palms circle and press (re-phase); R: Pakku's three-beat counter
#     (Ward-off, Squatting Whip freeze, slide step); shift: ice tunnelling breaststroke
# ==========================================================================================================
READY13 = NEUTRAL.but(rf=("g", 3.0, -1.6), lf=("g", -2.6, 2.2), ra=(-58, -14, 0), la=(-70, -18, 0), tyaw=-6,
                      head=(4, 0, 0), sink=0.8)
clip("water_phase_change_windup", 0.9, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.9, READY13, None)])
# L: Tai Chi push. Anticipation (sink into the knees on a wide stance, weight back, turn away, both hands
# draw a circle inward and the head follows), the push/turn on the beat (weight shifts into a bow stance, the
# waist unwinds, palms press), then a long follow-through. 2.0 s, strike at 0.8 s.
PC_SINK = READY13.but(rf=("g", 4.2, 0.0), lf=("g", -4.2, 0.0), hip=(-0.8, -2.0), lean=-5, tyaw=-30, sink=1.6,
                      ra=(-40, -46, 18), la=(-28, -34, 14), head=(6, -22, 0))
PC_CIRCLE = READY13.but(rf=("g", 3.8, 0.0), lf=("g", -3.8, 0.0), hip=(-0.4, -1.0), lean=-2, tyaw=-12, sink=1.4,
                        ra=(-150, -8, 24), la=(-146, -4, 22), head=(-10, -8, 0), shrug=0.5)
PC_PUSH = READY13.but(rf=("g", 3.0, -3.0), lf=("g", -2.6, 3.4), hip=(0.4, 1.6), lean=12, tyaw=26, sink=1.4,
                      ra=(-92, 12, 0), la=(-90, 8, 0), head=(10, 16, 0))
clip("water_phase_change_release", 2.0, [
    (0.0, READY13, "easeInOutSine"),
    (0.35, PC_SINK, "easeInOutCubic"),
    (0.6, PC_CIRCLE, "easeInCubic"),
    (0.8, PC_PUSH, "easeOutCubic"),
    (1.2, PC_PUSH.but(hip=(0.2, 1.6), lean=8, tyaw=18, sink=1.4, ra=(-72, 22, 6), la=(-70, 18, 4), head=(8, 10, 0)),
     "easeInOutSine"),
    (2.0, NEUTRAL, None)], strike=0.8)
WARDOFF13 = READY4.but(tyaw=-28, la=(-104, -40, 0), ra=(10, 0, 12), head=(0, -14, 0))
SQUAT13 = SQUAT.but(la=(-66, -2, 0), head=(10, -6, 0))
SLIDE13 = NEUTRAL.but(lf=("g", -2.2, 9.0), rf=("g", 3.0, 1.0), hip=(0.2, 5.6), lean=10, tyaw=-20, ra=(-30, 60, 20),
                      la=(-70, 30, 4), head=(2, -16, 0), sink=0.4)
clip("water_phase_change_counter_release", 2.4, [
    (0.0, READY13, "easeInOutSine"),
    (0.55, WARDOFF13, "easeInOutSine"),
    (0.8, WARDOFF13.but(la=(-80, 20, 10), tyaw=-34, head=(2, -20, 0)), "easeInOutCubic"),
    (1.15, SQUAT13, "easeOutSine"),
    (1.35, SQUAT13.but(la=(-62, 2, 0)), "easeInOutSine"),
    (1.8, SLIDE13, "easeInOutSine"),
    (2.4, NEUTRAL, None)], strike=1.15)
clip("water_phase_change_tunnel_release", 1.7, [
    (0.0, READY13, "easeInOutSine"),
    (0.35, READY13.but(ra=(-170, -6, 4), la=(-170, -6, 4), tyaw=0, lean=8, head=(-6, 0, 0), shrug=0.5), "easeInOutCubic"),
    (0.65, READY13.but(ra=(-60, 0, 80), la=(-60, 0, 80), tyaw=0, lean=22, hip=(0, 1.6), head=(10, 0, 0), sink=1.4), "easeOutSine"),
    (1.0, READY13.but(ra=(-20, 0, 50), la=(-20, 0, 50), tyaw=0, lean=20, hip=(0, 1.8), head=(12, 0, 0), sink=1.4), "easeInOutSine"),
    (1.7, NEUTRAL, None)], strike=0.65)

# ==========================================================================================================
# 14 Healing - submerge, lift, slow circular passes along the limb, long even breath, quiet legs
# ==========================================================================================================
READY14 = NEUTRAL.but(rf=SW_R, lf=SW_L, ra=(-66, -26, 0), la=(-56, -8, 0), lean=4, head=(22, -4, 0), sink=0.5)
clip("water_healing_windup", 1.5, [
    (0.0, NEUTRAL, "easeInOutSine"),
    (0.65, NEUTRAL.but(rf=SW_R, lf=SW_L, ra=(-30, -6, 0), la=(-30, -6, 0), lean=14, head=(30, 0, 0), sink=0.8), "easeInOutSine"),
    (1.5, READY14, None)])
clip("water_healing_charge_loop", 2.4, [
    (0.0, READY14, "easeInOutSine"),
    (0.6, READY14.but(ra=(-62, -12, 0), la=(-58, -6, 0), head=(20, -2, 0), shrug=0.3, hip=(0.6, 0.2)), "easeInOutSine"),
    (1.2, READY14.but(ra=(-74, -4, 0), la=(-56, -10, 0), head=(22, 2, 0), lean=5, shrug=0.3, sink=0.7), "easeInOutSine"),
    (1.8, READY14.but(ra=(-70, -30, 0), la=(-58, -6, 0), head=(23, -6, 0), shrug=0.0, hip=(-0.6, 0.0)), "easeInOutSine"),
    (2.4, READY14, None)])
clip("water_healing_release", 1.7, [
    (0.0, READY14, "easeInOutSine"),
    (0.6, READY14.but(ra=(-96, 20, 6), la=(-92, 20, 6), lean=0, head=(0, 0, 0), shrug=0.4), "easeOutSine"),
    (1.0, READY14.but(ra=(-60, 34, 14), la=(-60, 34, 14), lean=0, head=(4, 0, 0)), "easeInOutSine"),
    (1.7, NEUTRAL, None)], strike=0.6)
clip("water_healing_ally_release", 1.8, [
    (0.0, READY14, "easeInOutSine"),
    (0.6, READY14.but(ra=(-86, -6, 0), la=(-82, -4, 0), lean=8, hip=(0, 1.2), head=(6, 0, 0)), "easeInOutSine"),
    (1.0, READY14.but(ra=(-80, -12, 0), la=(-88, 2, 0), lean=8, hip=(0, 1.2), head=(6, 0, 0)), "easeInOutSine"),
    (1.3, READY14.but(ra=(-84, -2, 0), la=(-80, -8, 0), lean=6, hip=(0, 0.8), head=(6, 0, 0)), "easeInOutSine"),
    (1.8, NEUTRAL, None)], strike=0.6)
clip("water_healing_cleanse_release", 1.9, [
    (0.0, READY14, "easeInOutSine"),
    (0.5, READY14.but(ra=(-92, -20, 0), la=(-92, -20, 0), lean=0, head=(8, 0, 0)), "easeInOutSine"),
    (0.95, READY14.but(ra=(-18, -6, 0), la=(-18, -6, 0), lean=14, head=(30, 0, 0), sink=1.0), "easeInOutCubic"),
    (1.15, READY14.but(ra=(-36, 30, 30), la=(-36, 30, 30), lean=8, head=(16, 0, 0), sink=0.8), "easeOutBack"),
    (1.9, NEUTRAL, None)], strike=1.15)

# ==========================================================================================================
# 15 Plantbending - Foggy Swamp, deliberately NOT Tai Chi: rigid straight back, propeller arms, stomping feet,
#    step-and-shield with both forearms, then one elegant punch
# ==========================================================================================================
SHIELD15 = NEUTRAL.but(rf=("g", 4.0, -2.0), lf=("g", -3.6, 2.6), ra=(-100, -26, 0), la=(-100, -26, 0), head=(0, 0, 0),
                       sink=0.6)
STOMP_UP_R = dict(rf=("d", -48, 4), lf=("g", -2.4, 0.4), hip=(-1.4, 0))
STOMP_UP_L = dict(lf=("d", -48, 4), rf=("g", 2.6, -0.4), hip=(1.4, 0))
clip("water_plantbending_windup", 1.1, [
    (0.0, NEUTRAL, "linear"),
    (0.2, NEUTRAL.but(ra=(-90, 0, 0), la=(90, 0, 0), **STOMP_UP_R), "easeInCubic"),
    (0.35, NEUTRAL.but(rf=("g", 4.0, -2.0), lf=("g", -2.4, 0.4), ra=(-180, 0, 0), la=(0, 0, 0), head=(7, 0, 0)), "linear"),
    (0.6, NEUTRAL.but(ra=(-270, 0, 0), la=(-90, 0, 0), rf=("g", 4.0, -2.0), **{k: v for k, v in STOMP_UP_L.items() if k != "rf"}), "easeInCubic"),
    (0.75, NEUTRAL.but(rf=("g", 4.0, -2.0), lf=("g", -3.6, 2.6), ra=(-360, 0, 0), la=(-180, 0, 0), sink=0.6, head=(7, 0, 0)), "easeOutQuad"),
    (1.1, SHIELD15, None)], offsets=RIGID)
clip("water_plantbending_charge_loop", 1.2, [
    (0.0, SHIELD15, "linear"),
    (0.3, SHIELD15.but(ra=(-190, -8, 0), la=(-130, -8, 0), rf=("d", -40, 4), lf=("g", -3.0, 2.6), hip=(-1.2, 0.4)), "easeInQuad"),
    (0.45, SHIELD15.but(ra=(-235, -4, 0), la=(-190, -4, 0), head=(6, 0, 0)), "linear"),
    (0.75, SHIELD15.but(ra=(-325, -4, 0), la=(-280, -4, 0), lf=("d", -40, 4), rf=("g", 3.4, -2.0), hip=(1.2, -0.2)), "easeInQuad"),
    (0.9, SHIELD15.but(ra=(-370, -10, 0), la=(-340, -10, 0), head=(6, 0, 0)), "linear"),
    (1.2, SHIELD15.but(ra=(-460, -26, 0), la=(-460, -26, 0)), None)], loop=True, offsets=RIGID)
clip("water_plantbending_release", 1.2, [
    (0.0, SHIELD15, "linear"),
    (0.3, SHIELD15.but(lf=("d", -46, 4), rf=("g", 4.0, -2.0), hip=(1.2, -0.6), ra=(12, 0, 6), la=(-104, -30, 0)), "easeInCubic"),
    (0.45, SHIELD15.but(lf=("g", -3.4, 4.4), hip=(0, 1.0), ra=(12, 0, 6), la=(-100, -30, 0), sink=0.8, head=(7, 0, 0)), "linear"),
    (0.6, SHIELD15.but(lf=("g", -3.4, 4.4), hip=(0, 1.6), ra=(-92, -4, 0), la=(16, 0, 6), sink=0.8), "easeOutQuad"),
    (0.85, SHIELD15.but(lf=("g", -3.4, 4.4), hip=(0, 1.4), ra=(-90, -4, 0), la=(14, 0, 6), sink=0.8), "easeInOutQuad"),
    (1.2, NEUTRAL, None)], offsets=RIGID, strike=0.6)
clip("water_plantbending_drain_release", 1.5, [
    (0.0, SHIELD15, "linear"),
    (0.35, SHIELD15.but(ra=(-10, -10, 0), la=(-10, -10, 0), rf=("d", -44, 4), lf=("g", -3.0, 2.6), hip=(-1.2, 0.4)), "easeInCubic"),
    (0.5, SHIELD15.but(ra=(80, -10, 0), la=(80, -10, 0)), "linear"),
    (0.75, SHIELD15.but(ra=(170, -10, 0), la=(170, -10, 0)), "easeInQuad"),
    (0.9, SHIELD15.but(ra=(20, 0, 8), la=(20, 0, 8), hip=(0, -1.0), sink=1.0, head=(8, 0, 0)), "easeOutQuad"),
    (1.15, SHIELD15.but(ra=(18, 0, 8), la=(18, 0, 8), hip=(0, -0.8), sink=0.8), "easeInOutQuad"),
    (1.5, NEUTRAL, None)], offsets=RIGID, strike=0.9)
clip("water_plantbending_liquids_release", 1.3, [
    (0.0, SHIELD15, "linear"),
    (0.25, SHIELD15.but(rf=("d", -46, 4), lf=("g", -3.0, 2.6), hip=(-1.2, 0.4), ra=(-90, 90, 0), la=(-60, -10, 0)), "easeInCubic"),
    (0.4, SHIELD15.but(ra=(-90, 90, 0), la=(-60, -10, 0), head=(6, 8, 0)), "linear"),
    (0.6, SHIELD15.but(ra=(-90, -50, 0), la=(-60, -10, 0), hip=(0, 0.8)), "easeOutQuad"),
    (0.9, SHIELD15.but(ra=(-86, -46, 0), la=(-50, -10, 0), hip=(0, 0.6)), "easeInOutQuad"),
    (1.3, NEUTRAL, None)], offsets=RIGID, strike=0.6)

# ==========================================================================================================
# 16 Bloodbending - rigid, abrupt marionette: claws, twitching fingers, elbows jerking up in short arcs,
#    the whole body leaning back against the weight
# ==========================================================================================================
# Hunched shoulders (tpitch, shrug, head down/forward) over hips thrown BACK (negative lean), wide braced stance,
# forearms raised, hands hooked down like claws (arms high with the elbows out).
CLAW = dict(rf=("g", 5.0, -1.6), lf=("g", -4.4, 1.8), hip=(0.2, -1.8), lean=-12, sink=1.0, tpitch=12)
READY16 = NEUTRAL.but(ra=(-112, -14, 10), la=(-106, -14, 10), head=(26, 0, 4), head_fwd=1.0, shrug=1.0, **CLAW)
clip("water_bloodbending_windup", 1.0, [
    (0.0, NEUTRAL, "easeOutExpo"),
    (0.2, NEUTRAL.but(ra=(-60, -6, 4), la=(-20, 0, 4), head=(8, 0, 0), shrug=0.5, tpitch=5, lean=-4, sink=0.4), "step"),
    (0.45, NEUTRAL.but(ra=(-70, -8, 6), la=(-30, -4, 6), head=(12, 0, 2), shrug=0.6, tpitch=7, lean=-6, sink=0.6), "step"),
    (0.6, READY16.but(ra=(-126, -14, 12), la=(-100, -14, 10), head=(30, 0, 6), lean=-14), "easeOutExpo"),
    (0.75, READY16.but(ra=(-104, -14, 10), la=(-124, -14, 12), head=(24, 0, 2)), "step"),
    (1.0, READY16, "step")], offsets=RIGID)
_UP_R = dict(ra=(-128, -16, 12), head=(30, 0, 8), shrug=1.0, hip=(0.5, -1.9))
_UP_L = dict(la=(-124, -16, 12), head=(30, 0, -6), shrug=1.0, hip=(-0.1, -1.9))
clip("water_bloodbending_charge_loop", 1.6, [
    (0.0, READY16, "easeOutExpo"),
    (0.2, READY16.but(**_UP_R), "step"),
    (0.3, READY16.but(ra=(-132, -16, 12), head=(32, 0, 8), shrug=1.0, hip=(0.5, -1.9)), "step"),
    (0.45, READY16.but(ra=(-114, -14, 10), head=(24, 0, 2)), "easeOutExpo"),
    (0.6, READY16.but(**_UP_L), "step"),
    (0.7, READY16.but(la=(-128, -16, 12), head=(32, 0, -6), shrug=1.0, hip=(-0.1, -1.9)), "step"),
    (0.85, READY16.but(la=(-108, -14, 10), head=(24, 0, 2)), "easeOutExpo"),
    (1.0, READY16.but(ra=(-124, -16, 12), la=(-120, -16, 12), head=(34, 0, 4), lean=-14, tpitch=14), "step"),
    (1.1, READY16.but(ra=(-124, -16, 12), la=(-120, -16, 12), head=(34, 0, 4), lean=-14, tpitch=14), "easeOutExpo"),
    (1.2, READY16.but(ra=(-108, -14, 10), la=(-104, -14, 10), head=(22, 0, 8)), "step"),
    (1.4, READY16.but(head=(28, 0, -4)), "step"),
    (1.6, READY16, "step")], loop=True, offsets=RIGID)
_REL = dict(lean=-16, tpitch=8, shrug=1.0)
clip("water_bloodbending_release", 1.5, [
    (0.0, READY16, "easeOutExpo"),
    (0.2, READY16.but(ra=(-138, -14, 12), la=(-132, -14, 12), lean=-15, head=(20, 0, 4)), "step"),
    (0.4, READY16.but(ra=(-138, -14, 12), la=(-132, -14, 12), lean=-15, head=(20, 0, 4)), "easeOutExpo"),
    (0.55, READY16.but(ra=(-156, -14, 12), la=(-150, -14, 12), head=(10, 0, 4), **_REL), "step"),
    (0.8, READY16.but(ra=(-156, -14, 12), la=(-150, -14, 12), head=(10, 0, 4), **_REL), "easeOutExpo"),
    (0.95, READY16.but(ra=(-64, -16, 6), la=(-60, -16, 6), lean=-18, hip=(0.2, -2.2), head=(18, 0, 6), tpitch=6), "step"),
    (1.5, NEUTRAL, "easeOutExpo")], offsets=RIGID, strike=0.2)
clip("water_bloodbending_marionette_release", 1.6, [
    (0.0, READY16, "easeOutExpo"),
    (0.15, READY16.but(ra=(-154, -16, 12), la=(-90, -8, 6), roll=5, head=(24, 0, 10)), "step"),
    (0.4, READY16.but(ra=(-154, -16, 12), la=(-90, -8, 6), roll=5, head=(24, 0, 10)), "easeOutExpo"),
    (0.55, READY16.but(ra=(-90, -8, 6), la=(-154, -16, 12), roll=-5, head=(24, 0, -8)), "step"),
    (0.8, READY16.but(ra=(-90, -8, 6), la=(-154, -16, 12), roll=-5, head=(24, 0, -8)), "easeOutExpo"),
    (0.95, READY16.but(ra=(-146, -14, 12), la=(-146, -14, 12), lean=-15, head=(14, 0, 0)), "step"),
    (1.15, READY16.but(ra=(-146, -14, 12), la=(-146, -14, 12), lean=-15, head=(14, 0, 0)), "easeOutExpo"),
    (1.6, NEUTRAL, "easeOutExpo")], offsets=RIGID, strike=0.15)

# loops not declared loop=True above are the Tai Chi ones: mark them
for _n, _c in CLIPS.items():
    if _n.endswith("_charge_loop"):
        _c["loop"] = True


# ==========================================================================================================
# Families: (root, title) - the root names match WaterAbilityIds.FAMILIES; FAMILY_OF / TITLES feed the preview
# ==========================================================================================================
FAMILIES = [
    ("stream_the_water", "#1 Stream the Water - Beginning Posture (Ch'i Shih)"),
    ("water_bullet", "#2 Water Bullet - Grasp Sparrow's Tail, Push (An)"),
    ("water_whip", "#3 Water Whip - Single Whip (Tan Pien); kick = Turn and Strike with Heel"),
    ("water_shield", "#4 Water Shield - Grasp Sparrow's Tail, Ward-off Left (P'eng)"),
    ("ice_claws", "#5 Ice Claws - hip chamber, high guard, raking arcs"),
    ("water_cloak", "#6 Water Cloak - arms circle overhead and down"),
    ("ice_spear", "#7 Ice Spear - Turn and Strike with Heel (Chuan Shen Teng Chiao)"),
    ("ice_prison", "#8 Ice Prison - Brush Left Knee and Twist Step"),
    ("ice_sled", "#9 Ice Sled - Squatting Whip (Tan Pien Hsia Shih)"),
    ("ice_breath", "#10 Ice Breath - zero arm motion, breath and head"),
    ("water_spout", "#11 Water Spout - opposite-phase vertical arm circles, hips turning"),
    ("water_rings", "#12 Water Rings - horizontal circles at waist, chest, overhead"),
    ("phase_change", "#13 Phase Change - Pakku's counter: Ward-off, Squatting Whip, slide"),
    ("healing", "#14 Healing - slow passes along the limb"),
    ("plantbending", "#15 Plantbending - Foggy Swamp (rigid back, propeller arms, stomps)"),
    ("bloodbending", "#16 Bloodbending - rigid, abrupt marionette claws"),
]
FAMILY_OF, TITLES = {}, {}
for _n in CLIPS:
    _key = _n if _n.startswith("water_") else "water_" + _n   # the ride clips carry no water_ prefix (not catalog clips)
    _root, _title = max(((r, t) for r, t in FAMILIES if base(r) in _key), key=lambda rt: len(rt[0]))
    FAMILY_OF[_n] = "%02d_%s" % ([r for r, _ in FAMILIES].index(_root) + 1, _root)
    _phase = _key[len(base(_root)) + 1:].replace("_", " ")
    TITLES[_n] = "%s  -  %s" % (_title, _phase)


# ==========================================================================================================
# Writer
# ==========================================================================================================

def shifted_ticks(ticks, offset, end):
    """(key index, tick) pairs: interior keys moved by `offset` ticks (endpoints fixed), kept strictly
    increasing and inside (0, end); a key squeezed out by its neighbours is dropped."""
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


def build(name, spec):
    length = spec["length"]
    end = int(round(length * 20))
    keys = spec["keys"]
    ticks = [int(round(t * 20)) for t, _, _ in keys]
    if abs(ticks[0]) != 0 or ticks[-1] != end:
        raise SystemExit("%s: keys must run from 0 to the clip length" % name)
    for t, (ts, _, _) in zip(ticks, keys):
        if abs(t / 20.0 - ts) > 1e-9:
            raise SystemExit("%s: key %.4f is not on a whole tick" % (name, ts))
    solved = []
    worst_sink = 0.0
    for t, pose, e in keys:
        if e is not None and e not in rig.EASES:
            raise SystemExit("%s: unknown ease %s" % (name, e))
        ch, info = rig.solve(pose)
        worst_sink = max([worst_sink] + list(info["sink"].values()))
        solved.append(ch)
    bones = {}
    for bone in rig.BONE_ORDER:
        group = rig.GROUP_OF[bone]
        pairs = shifted_ticks(ticks, spec["offsets"][group], end)
        bones[bone] = {}
        for channel in rig.CHANNELS[bone]:
            kf = {}
            for idx, tick in pairs:
                vec = [round(float(v), 3) + 0.0 for v in solved[idx][(bone, channel)]]
                entry = {"vector": vec}
                e = keys[idx][2]
                if idx != len(keys) - 1 and e is not None:
                    entry["easing"] = e
                kf[rig.tick_key(tick)] = entry
            bones[bone][channel] = kf
    data = {"format_version": "1.8.0",
            "animations": {name: {"animation_length": length, "loop": bool(spec["loop"]), "bones": bones}},
            "geckolib_format_version": 2}
    return data, worst_sink


def main(argv):
    check = "--check" in argv
    sinks = []
    for name, spec in CLIPS.items():
        data, sink = build(name, spec)
        sinks.append((sink, name))
        if not check:
            with open(os.path.join(CLIP_DIR, name + ".json"), "w", encoding="utf-8") as f:
                json.dump(data, f, indent=1)
                f.write("\n")
    sinks.sort(reverse=True)
    deep = [(s, n) for s, n in sinks if s > SINK_LIMIT_PX]
    if deep:
        raise SystemExit("planted feet sink deeper than %.1f px: %s" % (SINK_LIMIT_PX, deep))
    print("%d clips %s; deepest planted-foot sink %.2f px (%s)" % (len(CLIPS), "checked" if check else "written",
                                                                     sinks[0][0], sinks[0][1]))
    for s, n in sinks[:8]:
        print("   sink %.2f px  %s" % (s, n))
    print("strike seconds:")
    for n, s in STRIKES.items():
        print("   %-48s %.2f / %.2f s" % (n, s, CLIPS[n]["length"]))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
