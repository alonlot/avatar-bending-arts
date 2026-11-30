"""Pose solver for the waterbending clips: a readable pose description in, playerAnimator JSON channels out.

Used by water_clips.py (the authoring script) and, for sampling the written JSON back, by water_preview.py.
No game code reads this file; the game reads the JSON it writes.

Conventions (playerAnimator 1.0.2-rc1+1.20, patched; see FireFistsAnimation's javadoc for the javap
evidence, and PlayerRendererMixin.applyBodyTransforms for the body bone):

  * arms / legs / torso / head "rotation": [xRot, yRot, zRot] degrees, used as written.
      pitch (x): 0 = hanging, negative = swung forward (-90 horizontal, -180 overhead); head: positive = look down
      yaw   (y): positive = turned toward the player's right (torso, head, and an arm raised forward)
      roll  (z): right limbs positive / left limbs negative = outward
  * arm "position": px added to the vanilla pivot (right (-5, 2, 0), left (5, 2, 0)); JSON y positive = up,
    z positive = back.
  * head "position": px added to (0, 0, 0); JSON y positive = up, z negative = forward.
  * body "rotation": the whole player, about a point 0.7 block above the feet (about hip height):
      x positive = lean FORWARD, y positive = turn right, z positive = lean to the player's left.
  * body "position": px (1/16 block) of whole-player offset: x positive = the player's LEFT, y positive = up,
    z positive = BACK.

Rig limits: the vanilla limbs are rigid (no elbow, no knee). A bent knee can only be shown by lowering the body
and splaying the straight legs; a planted foot that would need a shorter leg is drawn a little below the ground
(the "sink" this module reports), which in game reads as the weighted, bent leg. Sinks are kept under ~2.5 px.
"""
import math
from dataclasses import dataclass, field, replace

import numpy as np

S = 0.9375                     # PlayerRenderer model scale
ROOT_PX = 1.501 * 16.0         # model origin height above the feet, model px (before scale)
LEG_PX = 12.0 * S              # leg length, world px
HIP_UP = S * (ROOT_PX - 12.0)  # leg pivot height, world px (11.265)
HIP_R = 1.9 * S                # leg pivot half-width, world px
GROUND = HIP_UP - LEG_PX       # neutral sole height (0.015 px): the floor every planted foot is solved to
BODY_PIVOT_UP = 0.7 * 16.0     # body bone rotation pivot, world px
SHOULDER_RADIUS = 5.0

# playerAnimator ease names (Easing.easeFromString: strip "ease", upper-case, Ease.valueOf; "step" = CONSTANT).
EASES = {
    "linear", "step",
    "easeInSine", "easeOutSine", "easeInOutSine",
    "easeInQuad", "easeOutQuad", "easeInOutQuad",
    "easeInCubic", "easeOutCubic", "easeInOutCubic",
    "easeInQuart", "easeOutQuart", "easeInOutQuart",
    "easeInExpo", "easeOutExpo", "easeInOutExpo",
    "easeInCirc", "easeOutCirc", "easeInOutCirc",
    "easeInBack", "easeOutBack", "easeInOutBack",
}


def ease(name, x):
    """playerAnimator's Easing (easings.net formulas; javap'd constants c1 = 1.70158, c2 = c1 * 1.525)."""
    c1 = 1.70158
    c2 = c1 * 1.525
    c3 = c1 + 1.0
    if name == "linear":
        return x
    if name == "step":
        return 0.0
    if name == "easeInSine":
        return 1 - math.cos(x * math.pi / 2)
    if name == "easeOutSine":
        return math.sin(x * math.pi / 2)
    if name == "easeInOutSine":
        return -(math.cos(math.pi * x) - 1) / 2
    if name == "easeInQuad":
        return x * x
    if name == "easeOutQuad":
        return 1 - (1 - x) ** 2
    if name == "easeInOutQuad":
        return 2 * x * x if x < 0.5 else 1 - (-2 * x + 2) ** 2 / 2
    if name == "easeInCubic":
        return x ** 3
    if name == "easeOutCubic":
        return 1 - (1 - x) ** 3
    if name == "easeInOutCubic":
        return 4 * x ** 3 if x < 0.5 else 1 - (-2 * x + 2) ** 3 / 2
    if name == "easeInQuart":
        return x ** 4
    if name == "easeOutQuart":
        return 1 - (1 - x) ** 4
    if name == "easeInOutQuart":
        return 8 * x ** 4 if x < 0.5 else 1 - (-2 * x + 2) ** 4 / 2
    if name == "easeInExpo":
        return 0.0 if x == 0 else 2 ** (10 * x - 10)
    if name == "easeOutExpo":
        return 1.0 if x == 1 else 1 - 2 ** (-10 * x)
    if name == "easeInOutExpo":
        if x == 0 or x == 1:
            return x
        return 2 ** (20 * x - 10) / 2 if x < 0.5 else (2 - 2 ** (-20 * x + 10)) / 2
    if name == "easeInCirc":
        return 1 - math.sqrt(1 - x * x)
    if name == "easeOutCirc":
        return math.sqrt(1 - (x - 1) ** 2)
    if name == "easeInOutCirc":
        return ((1 - math.sqrt(1 - (2 * x) ** 2)) / 2 if x < 0.5
                else (math.sqrt(1 - (-2 * x + 2) ** 2) + 1) / 2)
    if name == "easeInBack":
        return c3 * x ** 3 - c1 * x * x
    if name == "easeOutBack":
        return 1 + c3 * (x - 1) ** 3 + c1 * (x - 1) ** 2
    if name == "easeInOutBack":
        return (((2 * x) ** 2 * ((c2 + 1) * 2 * x - c2)) / 2 if x < 0.5
                else ((2 * x - 2) ** 2 * ((c2 + 1) * (x * 2 - 2) + c2) + 2) / 2)
    raise ValueError("unknown ease %r" % name)


# ----------------------------------------------------------------------------------------------------------
# Pose description
# ----------------------------------------------------------------------------------------------------------

@dataclass(frozen=True)
class Pose:
    """One full-body pose. Arms are (pitch, swing, out): swing/out positive = away from the body's centre
    line for EITHER arm (mirrored per side when written), relative to the torso (the torso yaw is added).
    Feet: ('g', right_px, forward_px) planted on the ground, or ('d', pitch, out) a lifted leg pointing in
    that WORLD direction (pitch negative = forward, out positive = outward).
    hip: (right_px, forward_px) whole-body shift (the weight shift). lean: forward degrees. roll: degrees
    toward the player's LEFT. sink: extra px the body drops below what the straight legs allow (knees bend).
    head: (pitch_down, yaw_right, roll) in WORLD terms (the lean is compensated). head_fwd: px forward.
    """
    ra: tuple = (0.0, 0.0, 0.0)
    la: tuple = (0.0, 0.0, 0.0)
    tyaw: float = 0.0
    tpitch: float = 0.0
    lean: float = 0.0
    roll: float = 0.0
    hip: tuple = (0.0, 0.0)
    rf: tuple = ("g", HIP_R, 0.0)
    lf: tuple = ("g", -HIP_R, 0.0)
    sink: float = 0.0
    rise: float = 0.0
    head: tuple = (0.0, 0.0, 0.0)
    head_fwd: float = 0.0
    head_up: float = 0.0
    shrug: float = 0.0
    body_yaw: float = 0.0

    def but(self, **kw):
        return replace(self, **kw)


NEUTRAL = Pose()


def yaw_matrix(yaw_deg):
    """Whole-body yaw, positive = turn right (forward axis rotates toward +right)."""
    y = math.radians(yaw_deg)
    return np.array([[math.cos(y), math.sin(y), 0],
                     [-math.sin(y), math.cos(y), 0],
                     [0, 0, 1]])


def body_matrix(lean_deg, roll_deg, yaw_deg=0.0):
    # PoseStack: mulPose(Z), mulPose(Y), mulPose(X): vertex sees X first, then Y, then Z.
    l, r = math.radians(lean_deg), math.radians(roll_deg)
    rx = np.array([[1, 0, 0],
                   [0, math.cos(l), math.sin(l)],
                   [0, -math.sin(l), math.cos(l)]])
    rz = np.array([[math.cos(r), 0, -math.sin(r)],
                   [0, 1, 0],
                   [math.sin(r), 0, math.cos(r)]])
    return rz @ yaw_matrix(yaw_deg) @ rx


def leg_dir_model_to_char(pitch, roll):
    """ModelPart leg (pitch, roll) -> unit direction hip->sole in char frame (before the body transform)."""
    p, r = math.radians(pitch), math.radians(roll)
    mx, my, mz = -math.cos(p) * math.sin(r), math.cos(p) * math.cos(r), math.sin(p)
    return np.array([-mx, -mz, -my])


def char_dir_to_leg(d):
    """Unit char direction -> ModelPart (pitch, roll)."""
    d = d / np.linalg.norm(d)
    mx, my, mz = -d[0], -d[2], -d[1]
    pitch = math.degrees(math.asin(max(-1.0, min(1.0, mz))))
    roll = math.degrees(math.atan2(-mx, my))
    if abs(roll) > 90.0:
        # A leg raised past horizontal: the same direction as (pitch beyond +-90, roll - 180), which keeps
        # the roll small so the leg does not swing through a half turn when it is interpolated.
        roll -= math.copysign(180.0, roll)
        pitch = (-180.0 - pitch) if pitch < 0 else (180.0 - pitch)
    return pitch, roll


class SolveError(Exception):
    pass


def solve(pose):
    """Pose -> (channels, info). channels: {(bone, channel): [x, y, z]} in JSON terms."""
    R = body_matrix(pose.lean, pose.roll, pose.body_yaw)
    P = np.array([0.0, 0.0, BODY_PIVOT_UP])
    hips = {}
    for side, sign in (("right", 1.0), ("left", -1.0)):
        pre = np.array([sign * HIP_R, 0.0, HIP_UP])
        hips[side] = R @ (pre - P) + P + np.array([pose.hip[0], pose.hip[1], 0.0])
    feet = {"right": pose.rf, "left": pose.lf}
    # drop: the most stretched planted leg reaches the ground exactly.
    needs = []
    for side in ("right", "left"):
        foot = feet[side]
        if foot[0] != "g":
            continue
        h = hips[side]
        dh = math.hypot(foot[1] - h[0], foot[2] - h[1])
        if dh >= LEG_PX:
            raise SolveError("%s foot %.2f px from the hip horizontally: a %.2f px leg cannot reach" % (side, dh, LEG_PX))
        needs.append(math.sqrt(LEG_PX ** 2 - dh ** 2) - (h[2] - GROUND))
    drop = (min(needs) if needs else 0.0) - pose.sink + pose.rise
    info = {"drop": drop, "sink": {}}
    ch = {}
    for side, sign in (("right", 1.0), ("left", -1.0)):
        foot = feet[side]
        h = hips[side] + np.array([0, 0, drop])
        if foot[0] == "g":
            w = np.array([foot[1], foot[2], GROUND]) - h
            reach = np.linalg.norm(w)
            info["sink"][side] = LEG_PX - reach
            d = w / reach
        else:
            _, wp, wout = foot
            d = leg_dir_model_to_char(wp, wout if side == "right" else -wout)
            info["sink"][side] = 0.0
        local = R.T @ d
        pitch, roll = char_dir_to_leg(local)
        ch[(side + "_leg", "rotation")] = [pitch, 0.0, roll]
    ch[("body", "rotation")] = [pose.lean, pose.body_yaw, pose.roll]
    ch[("body", "position")] = [-pose.hip[0], drop, -pose.hip[1]]
    ch[("torso", "rotation")] = [pose.tpitch, pose.tyaw, 0.0]
    th = math.radians(pose.tyaw)
    dx, dz = SHOULDER_RADIUS - SHOULDER_RADIUS * math.cos(th), SHOULDER_RADIUS * math.sin(th)
    rp, rs, ro = pose.ra
    lp, ls, lo = pose.la
    ch[("right_arm", "rotation")] = [rp, rs + pose.tyaw, ro]
    ch[("left_arm", "rotation")] = [lp, -ls + pose.tyaw, -lo]
    ch[("right_arm", "position")] = [dx, pose.shrug, dz]
    ch[("left_arm", "position")] = [-dx, pose.shrug, -dz]
    hp, hy, hr = pose.head
    ch[("head", "rotation")] = [hp - pose.lean, hy - pose.body_yaw, hr]
    ch[("head", "position")] = [0.0, pose.head_up, -pose.head_fwd]
    return ch, info


GROUP_OF = {
    "body": "base", "right_leg": "base", "left_leg": "base",
    "torso": "torso", "right_arm": "arms", "left_arm": "arms", "head": "head",
}
BONE_ORDER = ["head", "torso", "right_arm", "left_arm", "right_leg", "left_leg", "body"]
CHANNELS = {"head": ("rotation", "position"), "torso": ("rotation",),
            "right_arm": ("rotation", "position"), "left_arm": ("rotation", "position"),
            "right_leg": ("rotation",), "left_leg": ("rotation",), "body": ("rotation", "position")}


def json_tick(key_str):
    """playerAnimator: (int)(Float.parseFloat(key) * 20f), in float32."""
    return int(np.float32(float(key_str)) * np.float32(20.0))


def tick_key(tick):
    s = repr(round(tick / 20.0, 4))
    if json_tick(s) != tick:
        raise SolveError("time string %s does not load as tick %d" % (s, tick))
    return s
