"""Loads the three committed playerAnimator clips and samples them the way the game does.

This reads the GAME'S DATA (src/main/resources/assets/avatarbending/player_animation/*.json), not the
Java constants, so the preview shows what the player will actually see (ledger ruling P16).

Everything below is what playerAnimator 1.0.2-rc1+1.20 (patched, the jar we ship) does, as recorded by
javap in FireFistsAnimation's javadoc and asserted against the real parser by FireFistsClipDriftTest:

  * keyframe tick = (int)(Float.parseFloat(key) * 20f); evaluated in float32 here with numpy;
  * a keyframe's "easing" shapes the segment LEAVING it; no "easing" = LINEAR; a bare-array keyframe is
    CONSTANT (rejected here: it is never what a 1C clip means); an unknown easing name silently becomes
    LINEAR in the game (rejected here, because that is always a typo);
  * ROTATION sign conversion (GeckoLibSerializer.readCollection): X and Y are negated ONLY when the bone is
    "body"; every other bone's rotation is used as written (degrees; the part's xRot/yRot/zRot);
  * POSITION conversion: body = (-x, y, z) px (then /16 -> blocks, whole-player translate, +Y up);
    any other bone = (x, -y, z) px added to the part's default pivot.

  RULING (P16 amendment): the plan/P16 wording "X and Y rotation negated, Z not" is applied to the `body`
  bone only. Applying it to arms/legs/torso contradicts the javap-verified jar and the passing
  FireFistsClipDriftTest (it would flip every arm pitch and the torso yaw).
"""
import json
import os

import numpy as np

import fire_fists_pose as mirror

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CLIP_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "player_animation")

# The head is keyed since the Northern Shaolin pass (an offset on the look direction); it is loaded
# so the clip parses, but it is cosmetic and is neither mirrored nor drawn by the skeleton preview.
KNOWN_BONES = ("right_arm", "left_arm", "torso", "right_leg", "left_leg", "head", "body")
EASES = (mirror.LINEAR, mirror.EASE_IN_QUAD, mirror.EASE_OUT_QUAD, mirror.EASE_IN_OUT_QUAD,
         mirror.EASE_IN_OUT_SINE, mirror.EASE_IN_CUBIC, mirror.EASE_OUT_CUBIC, mirror.EASE_OUT_CIRC,
         mirror.EASE_OUT_EXPO, mirror.EASE_OUT_BACK)

# Vanilla (classic) part defaults, model px. Arms: AnimationBuilder defaults, FistAnchor javap.
ARM_DEFAULT_PIVOT = {"right_arm": (-5.0, 2.0, 0.0), "left_arm": (5.0, 2.0, 0.0)}


class ClipError(Exception):
    pass


def convert_rotation(bone, vec):
    """playerAnimator's sign conversion for a JSON "rotation" vector (see module docstring)."""
    x, y, z = vec
    return (-x, -y, z) if bone == "body" else (x, y, z)


def convert_position(bone, vec):
    """playerAnimator's sign conversion for a JSON "position" vector, in px."""
    x, y, z = vec
    return (-x, y, z) if bone == "body" else (x, -y, z)


def _tick(key, where):
    tick = int(np.float32(key) * np.float32(20.0))
    if abs(float(key) * 20.0 - tick) > 1e-4:
        raise ClipError("%s: keyframe time %s is not a whole tick (the game would truncate it to tick %d)"
                        % (where, key, tick))
    return tick


class Axis3:
    """One bone channel (rotation or position): converted keyframes (tick, (x,y,z), ease)."""

    def __init__(self, bone, channel, raw, where):
        convert = convert_rotation if channel == "rotation" else convert_position
        keys = []
        for key, kf in raw.items():
            at = "%s %s.%s@%s" % (where, bone, channel, key)
            if not isinstance(kf, dict) or "vector" not in kf:
                raise ClipError(at + ": keyframe must be {\"vector\": [...]} (a bare array is CONSTANT in the game)")
            vec = kf["vector"]
            if len(vec) != 3:
                raise ClipError(at + ": vector must have 3 components")
            easing = kf.get("easing", mirror.LINEAR)
            if easing not in EASES:
                raise ClipError("%s: unknown easing %r (the game silently falls back to LINEAR)" % (at, easing))
            keys.append((_tick(key, at), tuple(convert(bone, tuple(float(c) for c in vec))), easing))
        keys.sort(key=lambda k: k[0])
        ticks = [k[0] for k in keys]
        if len(set(ticks)) != len(ticks):
            raise ClipError("%s %s.%s: two keyframes on one tick" % (where, bone, channel))
        self.keys = keys

    def sample(self, tick_f):
        keys = self.keys
        if tick_f <= keys[0][0]:
            return keys[0][1]
        if tick_f >= keys[-1][0]:
            return keys[-1][1]
        for i in range(1, len(keys)):
            bt, bv, be = keys[i - 1]
            at, av, _ = keys[i]
            if tick_f > at:
                continue
            e = mirror.ease(be, (tick_f - bt) / (at - bt))
            return tuple(b + (a - b) * e for b, a in zip(bv, av))
        return keys[-1][1]


class BoneState:
    """A bone's converted channels at one instant: rot = (xRot, yRot, zRot) deg; pos = px offset."""
    __slots__ = ("rot", "pos")

    def __init__(self, rot, pos):
        self.rot = rot
        self.pos = pos


class Clip:
    def __init__(self, name, length_s, loop, bones):
        self.name, self.length_s, self.loop, self.bones = name, length_s, loop, bones

    def state_at(self, t_seconds):
        """{bone: BoneState} at t seconds (no loop wrapping; callers wrap if they want to)."""
        tick_f = t_seconds * 20.0
        out = {}
        for bone in KNOWN_BONES:
            ch = self.bones.get(bone, {})
            rot = ch["rotation"].sample(tick_f) if "rotation" in ch else (0.0, 0.0, 0.0)
            pos = ch["position"].sample(tick_f) if "position" in ch else (0.0, 0.0, 0.0)
            out[bone] = BoneState(rot, pos)
        return out


def load_clip(name, directory=CLIP_DIR):
    path = os.path.join(directory, name + ".json")
    with open(path, "r", encoding="utf-8") as f:
        data = json.load(f)
    anims = data.get("animations", {})
    if list(anims) != [name]:
        raise ClipError("%s: expected exactly one animation named %r, found %s" % (path, name, list(anims)))
    a = anims[name]
    bones = {}
    for bone, channels in a.get("bones", {}).items():
        if bone not in KNOWN_BONES:
            raise ClipError("%s: bone %r is keyed but the preview does not model it"
                            % (name, bone))
        bones[bone] = {}
        for channel, raw in channels.items():
            if channel not in ("rotation", "position"):
                raise ClipError("%s: bone %s channel %r unsupported" % (name, bone, channel))
            bones[bone][channel] = Axis3(bone, channel, raw, name)
    return Clip(name, float(a["animation_length"]), bool(a.get("loop", False)), bones)


def load_all(directory=CLIP_DIR):
    return {n: load_clip(n, directory) for n in mirror.CLIP_NAMES}


def to_pose(states):
    """Fold JSON bone states into the Java Pose layout (torsoYaw = -JSON torso Y; shoulders = arm pos x/z)."""
    ra, la, to, rl, ll, bd = (states[b] for b in ("right_arm", "left_arm", "torso", "right_leg", "left_leg", "body"))
    return mirror.Pose(
        right_arm_pitch=ra.rot[0], right_arm_roll=ra.rot[2],
        left_arm_pitch=la.rot[0], torso_yaw=-to.rot[1],
        right_leg_pitch=rl.rot[0], right_leg_roll=rl.rot[2],
        left_leg_pitch=ll.rot[0], left_leg_roll=ll.rot[2],
        body_height=bd.pos[1], left_arm_roll=la.rot[2],
        right_shoulder_x=ra.pos[0], right_shoulder_z=ra.pos[2],
        left_shoulder_x=la.pos[0], left_shoulder_z=la.pos[2])


def unlisted_components(states):
    """Components the Java Pose does not carry; FireFistsAnimation's javadoc says they are keyed 0.
    (The torso's pitch and the head are keyed but cosmetic: not mirrored, not listed here.)"""
    ra, la, to, rl, ll, bd = (states[b] for b in ("right_arm", "left_arm", "torso", "right_leg", "left_leg", "body"))
    return {
        "right_arm yaw": ra.rot[1], "left_arm yaw": la.rot[1],
        "right_arm pos y": ra.pos[1], "left_arm pos y": la.pos[1],
        "torso roll": to.rot[2],
        "torso pos": max(abs(c) for c in to.pos),
        "right_leg yaw": rl.rot[1], "left_leg yaw": ll.rot[1],
        "right_leg pos": max(abs(c) for c in rl.pos), "left_leg pos": max(abs(c) for c in ll.pos),
        "body rot": max(abs(c) for c in bd.rot),
        "body pos x": bd.pos[0], "body pos z": bd.pos[2],
    }
