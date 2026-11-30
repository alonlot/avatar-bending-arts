"""Pose-level authoring for the fire playerAnimator clips (lane-fire animation pass).

Every fire clip JSON under assets/avatarbending/player_animation/ is GENERATED from the family
modules in families/*.py by build_fire_clips.py. Author poses here, never the JSON by hand.

Rig facts (javap-verified, see FireFistsAnimation's javadoc):
  * arms, legs, torso, head: JSON rotation = (pitch, yaw, roll) degrees, used as written.
    Arm pitch 0 = hanging, -90 = forward, -180 = overhead, + = drawn back. Arm roll: right +
    = outward, left - = outward. Leg pitch - = forward, + = back; leg roll right + = outward.
    Torso pitch + = lean forward; torso JSON yaw = -(mod yaw), mod yaw + = right shoulder forward.
    Head pitch + = chin down; head keys are an OFFSET on the look direction (AdditiveHeadModifier).
  * the vanilla arm/leg is RIGID (no elbow/knee). Legs are 12 px: a leg at pitch p, roll r lifts
    its sole 12 (1 - cos p cos r) px, so a grounded pose lowers the whole body (body bone y,
    negative = down) by the smaller lift: the lower sole stays on the ground.
  * the torso yaws about its own centre but the arms do not follow it: the shoulders are moved by
    arm position (5 (1 - cos y), 0, 5 sin y) for the right arm and its negative for the left.
  * a keyframe's easing shapes the segment LEAVING it; times are whole ticks (0.05 s).
"""
import json
import math
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")

# Every name playerAnimator's Easing.easeFromString maps to a real Ease (anything else silently
# becomes LINEAR in game, so it is rejected here).
EASES = {"linear", "step"} | {
    "ease%s%s" % (d, f)
    for d in ("In", "Out", "InOut")
    for f in ("Sine", "Quad", "Cubic", "Quart", "Quint", "Expo", "Circ", "Back", "Elastic", "Bounce")
}
# Eases that overshoot their target; never on legs or body (feet would sink below the ground).
OVERSHOOT = {e for e in EASES if "Back" in e or "Elastic" in e or "Bounce" in e}

LIMBS = ("right_arm", "left_arm", "torso", "right_leg", "left_leg", "head")
ZERO = (0.0, 0.0, 0.0)


class Pose:
    """A full-body pose. Unset parts are neutral. body_y None = derived from the legs (grounded)."""

    FIELDS = ("ra", "la", "rl", "ll", "torso", "head", "head_pos", "body_rot", "body_y", "body_x", "body_z")

    def __init__(self, ra=ZERO, la=ZERO, rl=ZERO, ll=ZERO, torso=ZERO, head=ZERO, head_pos=ZERO,
                 body_rot=ZERO, body_y=None, body_x=0.0, body_z=0.0):
        self.ra, self.la, self.rl, self.ll = tuple(ra), tuple(la), tuple(rl), tuple(ll)
        self.torso, self.head, self.head_pos = tuple(torso), tuple(head), tuple(head_pos)
        self.body_rot, self.body_y, self.body_x, self.body_z = tuple(body_rot), body_y, body_x, body_z

    def but(self, **kw):
        d = {f: getattr(self, f) for f in self.FIELDS}
        d.update(kw)
        return Pose(**d)

    def mirror(self):
        """Left/right mirror: swap limbs, negate yaw and roll."""
        m = lambda v: (v[0], -v[1], -v[2])
        return Pose(ra=m(self.la), la=m(self.ra), rl=m(self.ll), ll=m(self.rl), torso=m(self.torso),
                    head=m(self.head), head_pos=(-self.head_pos[0], self.head_pos[1], self.head_pos[2]),
                    body_rot=m(self.body_rot), body_y=self.body_y, body_x=-self.body_x, body_z=self.body_z)


NEUTRAL = Pose()


def lift(rot):
    return 12.0 * (1.0 - math.cos(math.radians(rot[0])) * math.cos(math.radians(rot[2])))


def ground_drop(p):
    """px the body must be lowered (negative y) so the lower sole touches the ground."""
    return -min(lift(p.rl), lift(p.ll))


def shoulders(torso_json_yaw):
    y = math.radians(torso_json_yaw)
    dx, dz = 5.0 * (1.0 - math.cos(y)), 5.0 * math.sin(y)
    return (dx, 0.0, dz), (-dx, 0.0, -dz)


def _r(v, nd=3):
    out = []
    for c in v:
        c = round(float(c), nd)
        out.append(0 if c == 0 else (int(c) if c == int(c) else c))
    return out


def _tkey(t):
    ticks = round(t * 20)
    if abs(ticks - t * 20) > 1e-6:
        raise ValueError("time %s is not a whole tick" % t)
    s = "%.2f" % (ticks / 20.0)
    s = s.rstrip("0")
    return s + "0" if s.endswith(".") else s


class Clip:
    """keys: list of (time, Pose, ease) where ease is a name or {bone or '*': name}."""

    def __init__(self, name, length, keys, loop=False):
        self.name, self.length, self.keys, self.loop = name, length, sorted(keys, key=lambda k: k[0]), loop

    def ease_for(self, ease, bone):
        if ease is None:
            return None
        if isinstance(ease, str):
            e = ease
        else:
            e = ease.get(bone, ease.get("*"))
        if e is not None and e not in EASES:
            raise ValueError("%s: unknown easing %r" % (self.name, e))
        if e in OVERSHOOT and bone in ("right_leg", "left_leg", "body"):
            e = "easeOutCubic"  # overshoot on a leg would push a sole through the ground
        return e

    def body_y(self, p):
        return ground_drop(p) if p.body_y is None else p.body_y

    def to_json(self):
        bones = {b: {} for b in LIMBS}
        bones["body"] = {}
        use_body_rot = any(p.body_rot != ZERO for _, p, _ in self.keys)
        use_head_pos = any(p.head_pos != ZERO for _, p, _ in self.keys)
        for t, p, ease in self.keys:
            k = _tkey(t)

            def put(bone, channel, vec):
                e = self.ease_for(ease, bone)
                entry = {"vector": _r(vec)}
                if e is not None and e != "linear":
                    entry["easing"] = e
                bones[bone].setdefault(channel, {})[k] = entry

            rs, ls = shoulders(p.torso[1])
            put("right_arm", "rotation", p.ra)
            put("right_arm", "position", rs)
            put("left_arm", "rotation", p.la)
            put("left_arm", "position", ls)
            put("torso", "rotation", p.torso)
            put("right_leg", "rotation", p.rl)
            put("left_leg", "rotation", p.ll)
            put("head", "rotation", p.head)
            if use_head_pos:
                put("head", "position", p.head_pos)
            put("body", "position", (p.body_x, self.body_y(p), p.body_z))
            if use_body_rot:
                put("body", "rotation", p.body_rot)
        return {
            "format_version": "1.8.0",
            "animations": {self.name: {
                "animation_length": self.length,
                "loop": self.loop,
                "bones": bones,
            }},
            "geckolib_format_version": 2,
        }

    def write(self):
        path = os.path.join(CLIP_DIR, self.name + ".json")
        with open(path, "w") as f:
            json.dump(self.to_json(), f, indent=2)
            f.write("\n")
        return path


def chain(name, length, keys, loop=False):
    return Clip(name, length, keys, loop)
