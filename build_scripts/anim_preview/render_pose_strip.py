"""Fire Fists skeleton-projection preview (Plan 1C Task 7, ledger ruling P16).

    python build_scripts/anim_preview/render_pose_strip.py            # drift check, then both PNGs
    python build_scripts/anim_preview/render_pose_strip.py --check-only

Writes build_scripts/anim_preview/output/fire_fists_windup_release.png and fire_fists_charge_loop.png.

HONESTY: this is a 3D SKELETON PROJECTION of the vanilla player model (head, torso, both arms, both legs,
as wireframe boxes + bone lines), posed from the three committed JSON clips the game loads and drawn in
SIDE and FRONT orthographic views. It is NOT a game render: no skin, no hands/fingers, no cloth, no lighting,
no camera, no interpolation between ticks, no bend channel, classic (not slim) arms.

Posing chain, per part (verified by javap; see FistAnchor / FireFistsAnimation javadocs):
  pivot (+ JSON position for arms) -> rotationZYX(zRot, yRot, xRot) = Rz*Ry*Rx (pitch first, then yaw, then
  roll about the parent's Z) -> model px, +Y down, -Z forward, -X = the player's right -> entity space:
  right = -0.9375*x/16, forward = -0.9375*z/16, up = 0.9375*(1.501 - y/16) + bodyHeight/16.
Torso: pivot (0,0,0), yaw only. Arms are ROOT parts (not children of the torso): the hip turn reaches them
only through the JSON shoulder-position keys, exactly as in the game. JSON rotations are used as written
except on the `body` bone (see json_clips.py). The marked ring is FistAnchor's (Task 5B) right-fist position,
computed by the Python mirror of FistAnchor from the mirror's Pose and cross-checked against this
skeleton's own hand end over a dense grid; a mismatch aborts, like a drift failure.

The script refuses to write an image unless drift_check passes (mirror vs JSON vs Java constants).
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import drift_check
import fire_fists_pose as mirror
import json_clips

HERE = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.join(HERE, "output")

# --- vanilla classic player model (HumanoidModel.createMesh / PlayerModel), model px, +Y down ---
# (name, bone, pivot, box (x, y, z, w, h, d) in part-local px, bone end in part-local px, colour)
# Arm pivot/box and the 10 px hand end are javap-verified (FistAnchor). Torso/head/leg values are the standard
# vanilla numbers (legs pivot at x = -/+1.9, y = 12); they were NOT re-javap'd for this task.
PARTS = [
    ("head", None, (0, 0, 0), (-4, -8, -4, 8, 8, 8), (0, -4, 0), (175, 175, 185)),
    ("torso", "torso", (0, 0, 0), (-4, 0, -2, 8, 12, 4), (0, 12, 0), (235, 235, 235)),
    ("left_leg", "left_leg", (1.9, 12, 0), (-2, 0, -2, 4, 12, 4), (0, 12, 0), (120, 150, 235)),
    ("right_leg", "right_leg", (-1.9, 12, 0), (-2, 0, -2, 4, 12, 4), (0, 12, 0), (140, 205, 120)),
    ("left_arm", "left_arm", (5, 2, 0), (-1, -2, -2, 4, 12, 4), (0, mirror.FIST_DOWN_ARM_PX, 0), (70, 195, 235)),
    ("right_arm", "right_arm", (-5, 2, 0), (-3, -2, -2, 4, 12, 4), (0, mirror.FIST_DOWN_ARM_PX, 0), (255, 125, 45)),
]
BOX_EDGES = [(0, 1), (1, 3), (3, 2), (2, 0), (4, 5), (5, 7), (7, 6), (6, 4), (0, 4), (1, 5), (2, 6), (3, 7)]

BG = (24, 24, 28)
GROUND = (95, 95, 108)
TEXT = (225, 225, 232)
DIM = (150, 150, 162)
ANCHOR = (255, 70, 210)
STRIKE_BORDER = (255, 210, 60)

SS = 2                      # supersampling factor
CELL_W, CELL_H = 170, 232
VIEW_PPB = 100.0            # px per block in a cell
GROUND_Y = 212              # cell y of the ground line
LEFT_MARGIN = 112
HEADER_H = 92
LABEL_H = 26
FOOTER_H = 44


def rot_zyx(rx_deg, ry_deg, rz_deg):
    """Quaternionf.rotationZYX(zRot, yRot, xRot) as a matrix: Rz * Ry * Rx (right-handed)."""
    x, y, z = (math.radians(a) for a in (rx_deg, ry_deg, rz_deg))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def model_to_char(p_model, body_px):
    """Model px (+Y down, -Z fwd, -X = player's right) -> (right, forward, up) in blocks."""
    s, px = mirror.MODEL_SCALE, mirror.PX_PER_BLOCK
    return np.array([-s * p_model[0] / px,
                     -s * p_model[2] / px,
                     s * (mirror.MODEL_ROOT_HEIGHT_BLOCKS - p_model[1] / px) + body_px / px])


def pose_skeleton(states):
    """{part: dict(corners[8,3], root[3], end[3], colour)} in (right, forward, up) blocks."""
    body_px = states["body"].pos[1]
    out = {}
    for name, bone, pivot, box, bone_end, colour in PARTS:
        if bone is None:
            rot, pos = np.eye(3), np.zeros(3)
        else:
            st = states[bone]
            rot = rot_zyx(*st.rot)
            pos = np.array(st.pos)
        origin = np.array(pivot, dtype=float) + (pos if bone is not None else 0.0)
        x, y, z, w, h, d = box
        corners = np.array([[x + i * w, y + j * h, z + k * d] for i in (0, 1) for j in (0, 1) for k in (0, 1)],
                           dtype=float)
        to_model = lambda local: origin + rot @ np.asarray(local, dtype=float)
        out[name] = {
            "corners": np.array([model_to_char(to_model(c), body_px) for c in corners]),
            "root": model_to_char(origin, body_px),
            "end": model_to_char(to_model(bone_end), body_px),
            "colour": colour,
        }
    return out


def mirror_fist(t, clip_name):
    """FistAnchor mirror position of the right fist as (right, forward, up) blocks, yBodyRot = 0."""
    m = mirror.charge_loop_pose_at(t) if clip_name == "fire_fists_charge_loop" else mirror.pose_at(clip_name, t)
    x, y, z = mirror.right_fist_local_offset(0.0, mirror.arm_pose_of(m))
    return np.array([-x, z, y])         # yBodyRot 0: right = -worldX, forward = +worldZ


def verify_anchor_matches_skeleton(clips):
    """The skeleton's own right-hand end must coincide with the FistAnchor mirror at every grid sample."""
    worst = 0.0
    for name in mirror.CLIP_NAMES:
        steps = int(round(mirror.CLIP_SECONDS[name] * drift_check.GRID_PER_SECOND))
        for i in range(steps + 1):
            t = i / drift_check.GRID_PER_SECOND
            sk = pose_skeleton(clips[name].state_at(t))["right_arm"]["end"]
            d = float(np.linalg.norm(sk - mirror_fist(t, name)))
            worst = max(worst, d)
            if d > 1e-4:   # the clip generator rounds JSON to 3 decimals (shoulder px), ~1e-6 block
                raise SystemExit("FistAnchor mirror disagrees with the skeleton's hand end by %.6f block in %s at "
                                 "t=%.4f s (skeleton %s, anchor %s)" % (d, name, t, sk, mirror_fist(t, name)))
    return worst


def lowest_sole(clips):
    """Lowest sole corner height (blocks) over every clip: should stay near 0 if bodyHeight is right."""
    lo, hi = 9.0, -9.0
    for name in mirror.CLIP_NAMES:
        steps = int(round(mirror.CLIP_SECONDS[name] * drift_check.GRID_PER_SECOND))
        for i in range(steps + 1):
            sk = pose_skeleton(clips[name].state_at(i / drift_check.GRID_PER_SECOND))
            for leg in ("left_leg", "right_leg"):
                sole = sk[leg]["end"][2]
                lo, hi = min(lo, sole), max(hi, sole)
    return lo, hi


def project(pt, view):
    """(right, forward, up) -> (screen_x_blocks, screen_up_blocks, depth_toward_camera)."""
    if view == "side":      # camera on the player's right; forward is screen-right
        return pt[1], pt[2], pt[0]
    return -pt[0], pt[2], pt[1]     # front: viewer faces the player, so the player's right is on screen-left


def to_px(sx, su, ox, oy):
    return ((ox + CELL_W / 2 + sx * VIEW_PPB) * SS, (oy + GROUND_Y - su * VIEW_PPB) * SS)


def draw_cell(draw, sk, path, ox, oy, view, fist, highlight):
    L = lambda a, b, col, w: draw.line([to_px(*project(a, view)[:2], ox, oy), to_px(*project(b, view)[:2], ox, oy)],
                                       fill=col, width=int(w * SS))
    draw.line([((ox + 8) * SS, (oy + GROUND_Y) * SS), ((ox + CELL_W - 8) * SS, (oy + GROUND_Y) * SS)],
              fill=GROUND, width=SS)
    if len(path) > 1:
        pts = [to_px(*project(p, view)[:2], ox, oy) for p in path]
        draw.line(pts, fill=(135, 40, 110), width=SS)
    order = sorted(sk, key=lambda n: float(np.mean([project(c, view)[2] for c in sk[n]["corners"]])))
    for name in order:
        part = sk[name]
        dim = tuple(int(c * 0.55) for c in part["colour"]) if name.startswith("left") and view == "side" else part["colour"]
        for a, b in BOX_EDGES:
            L(part["corners"][a], part["corners"][b], tuple(int(c * 0.6) for c in dim), 1)
        L(part["root"], part["end"], dim, 3)
        cx, cy = to_px(*project(part["root"], view)[:2], ox, oy)
        r = 2.5 * SS
        draw.ellipse([cx - r, cy - r, cx + r, cy + r], fill=dim)
    fx, fy = to_px(*project(fist, view)[:2], ox, oy)
    for r, wd in ((7, 2), (3, 2)):
        draw.ellipse([fx - r * SS, fy - r * SS, fx + r * SS, fy + r * SS], outline=ANCHOR, width=wd * SS)
    if highlight:
        draw.rectangle([(ox + 1) * SS, (oy + 1) * SS, (ox + CELL_W - 2) * SS, (oy + CELL_H - 2) * SS],
                       outline=STRIKE_BORDER, width=2 * SS)


def font(size, bold=False):
    for name in (("arialbd.ttf" if bold else "arial.ttf"), "DejaVuSans.ttf"):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default(size)


def fist_path(clip, name):
    steps = int(round(mirror.CLIP_SECONDS[name] * drift_check.GRID_PER_SECOND))
    return [pose_skeleton(clip.state_at(i / drift_check.GRID_PER_SECOND))["right_arm"]["end"]
            for i in range(steps + 1)]


def render(sequences, title, out_path, verdict, extra_note):
    """sequences = [(clip_name, clip, [(t, label)], tag)]; one image, side row over front row."""
    frames = [(n, c, t, lab, tag) for (n, c, fl, tag) in sequences for (t, lab) in fl]
    width = LEFT_MARGIN + CELL_W * len(frames) + 12
    height = HEADER_H + LABEL_H + 2 * CELL_H + FOOTER_H
    canvas = Image.new("RGB", (width * SS, height * SS), BG)
    draw = ImageDraw.Draw(canvas)
    paths = {n: fist_path(c, n) for (n, c, _, _) in sequences}
    for i, (name, clip, t, label, tag) in enumerate(frames):
        sk = pose_skeleton(clip.state_at(t))
        fist = mirror_fist(t, name)
        hl = name == "fire_fists_release" and abs(t - mirror.STRIKE_SECONDS) < 1e-9
        for row, view in enumerate(("side", "front")):
            draw_cell(draw, sk, paths[name], LEFT_MARGIN + i * CELL_W, HEADER_H + LABEL_H + row * CELL_H,
                      view, fist, hl)
    img = canvas.resize((width, height), Image.LANCZOS)
    d = ImageDraw.Draw(img)
    f_t, f_s, f_b = font(15, True), font(12), font(12, True)
    d.text((12, 8), title, fill=TEXT, font=f_t)
    d.text((12, 30), "SKELETON PROJECTION of the committed JSON clips - not a game render (no skin, hands, bends, "
                     "camera or tick interpolation).", fill=(255, 190, 90), font=f_s)
    d.text((12, 47), "Vanilla classic model, ModelPart rotation order ZYX (pitch, then yaw, then roll); JSON rotations "
                     "as written except the body bone; arm pivots follow the JSON shoulder keys.", fill=DIM, font=f_s)
    d.text((12, 64), "Orange = right (striking) arm, cyan = left arm, green/blue = legs.  Magenta ring = FistAnchor "
                     "(Task 5B) right-fist point; magenta line = its path over the clip.  " + extra_note,
           fill=DIM, font=f_s)
    for i, (name, clip, t, label, tag) in enumerate(frames):
        hl = name == "fire_fists_release" and abs(t - mirror.STRIKE_SECONDS) < 1e-9
        d.text((LEFT_MARGIN + i * CELL_W + 8, HEADER_H + 5), "%s %s" % (tag, label), fill=STRIKE_BORDER if hl else TEXT,
               font=f_b)
    for row, lines in enumerate((("SIDE", "from the player's", "right; fwd = right"),
                                 ("FRONT", "viewer faces the", "player; his right", "is on the left"))):
        y = HEADER_H + LABEL_H + row * CELL_H + 70
        for j, ln in enumerate(lines):
            d.text((10, y + j * 15), ln, fill=TEXT if j == 0 else DIM, font=f_b if j == 0 else f_s)
    d.text((12, height - FOOTER_H + 8), "drift check " + verdict, fill=(120, 220, 140), font=f_b)
    d.text((12, height - FOOTER_H + 25), "Legs/torso have no knees; fist = far end of the 12 px arm box (not the "
                                         "knuckle centre). Regenerate: python build_scripts/anim_preview/"
                                         "render_pose_strip.py", fill=DIM, font=f_s)
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    img.save(out_path)
    print("wrote %s (%dx%d, %d frames)" % (out_path, width, height, len(frames)))


def main(argv):
    ok, verdict, failures = drift_check.run()
    if not ok:
        bar = "!" * 78
        print(bar, file=sys.stderr)
        print("ANIMATION DRIFT: the Python mirror, the JSON clips and the Java source disagree.", file=sys.stderr)
        for f in failures:
            print("  - " + f, file=sys.stderr)
        print("Reconcile fire_fists_pose.py <-> player_animation/*.json <-> FireFistsAnimation.java/FistAnchor.java, "
              "then re-run. No image was written.", file=sys.stderr)
        print(bar, file=sys.stderr)
        return 1
    clips = json_clips.load_all()
    worst = verify_anchor_matches_skeleton(clips)
    lo, hi = lowest_sole(clips)
    print("drift check " + verdict)
    print("skeleton hand end == FistAnchor mirror over the grid (max %.1e block); sole height range "
          "%.4f..%.4f block over all clips" % (worst, lo, hi))
    if "--check-only" in argv:
        return 0
    wu = [(i / 10.0, "%.1fs" % (i / 10.0)) for i in range(int(round(mirror.WINDUP_SECONDS * 10)) + 1)]
    re_ = [(i / 10.0, "%.1fs" % (i / 10.0) + (" STRIKE" if abs(i / 10.0 - mirror.STRIKE_SECONDS) < 1e-9 else ""))
           for i in range(int(round(mirror.RELEASE_SECONDS * 10)) + 1)]
    render([("fire_fists_windup", clips["fire_fists_windup"], wu, "WINDUP"),
            ("fire_fists_release", clips["fire_fists_release"], re_, "RELEASE")],
           "FIRE FISTS - windup (%.1f s) then release (%.1f s), 0.1 s per frame" % (mirror.WINDUP_SECONDS, mirror.RELEASE_SECONDS),
           os.path.join(OUT_DIR, "fire_fists_windup_release.png"), verdict,
           "Yellow frame = STRIKE_SECONDS.")
    cl = [(i * mirror.CHARGE_LOOP_SECONDS / 8.0, "%.3fs" % (i * mirror.CHARGE_LOOP_SECONDS / 8.0)) for i in range(9)]
    render([("fire_fists_charge_loop", clips["fire_fists_charge_loop"], cl, "LOOP")],
           "FIRE FISTS - charge loop (%.1f s, looping), %.4g s per frame" % (mirror.CHARGE_LOOP_SECONDS, mirror.CHARGE_LOOP_SECONDS / 8.0),
           os.path.join(OUT_DIR, "fire_fists_charge_loop.png"), verdict, "")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
