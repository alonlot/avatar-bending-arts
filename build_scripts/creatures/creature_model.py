"""Creature model pipeline (creatures lane, ruling C-2: one Python source of truth per model).

A species script describes its model as bones with boxes, its animations as keyframes, and its
look as a paint function over 3D surface points. This module then:

  * packs every box into the texture with a shelf packer (vanilla box UV: each box needs a
    (2d + 2w) x (d + h) cell), so texture offsets are never hand-computed;
  * writes the Java geometry class (createBodyLayer with CubeListBuilder / PartPose);
  * writes the Java animation class (vanilla AnimationDefinition keyframes);
  * paints the texture: for every texel of every face it computes the texel's centre in ENTITY
    space (through the bones' default pivots and rotations) and its outward normal, and asks the
    species' paint function for a colour. Markings defined in entity space therefore run
    continuously across boxes (a stripe from the tail over the back onto the head).

Coordinates are vanilla model units: 16 units = 1 block, +y is DOWN, the entity faces -z.
The face/UV layout below was read from ModelPart.Cube (1.20.1):
  top    (y0) at (u+d,      v,     w, d): column -> +x, row 0 = z1 (back), row d-1 = z0 (front)
  bottom (y1) at (u+d+w,    v,     w, d): column -> +x, row 0 = z1, row d-1 = z0
  west   (x0) at (u,        v+d,   d, h): column 0 = z1 (back) .. z0 (front); row -> +y
  north  (z0) at (u+d,      v+d,   w, h): column -> +x; row -> +y          (the FRONT face)
  east   (x1) at (u+d+w,    v+d,   d, h): column 0 = z0 (front) .. z1 (back); row -> +y
  south  (z1) at (u+2d+w,   v+d,   w, h): column 0 = x1 .. x0; row -> +y   (the BACK face)
(mirror=True swaps x0/x1 and flips u; this pipeline never mirrors, it paints both sides.)
"""

from __future__ import annotations

import math
import os
from dataclasses import dataclass, field
from typing import Callable

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
JAVA_DIR = os.path.join(ROOT, "src", "main", "java", "com", "avatarbending", "client", "creatures", "model")
TEX_DIR = os.path.join(ROOT, "src", "main", "resources", "assets", "avatarbending", "textures", "entity", "creatures")
JAVA_PACKAGE = "com.avatarbending.client.creatures.model"


@dataclass
class Box:
    origin: tuple  # (x, y, z) min corner in bone space
    size: tuple    # (w, h, d), integers
    inflate: float = 0.0
    tag: str = ""  # free label for the painter ("fur", "horn", ...)
    uv: tuple = (0, 0)  # filled by the packer
    bone: "Bone" = None


@dataclass
class Bone:
    name: str
    parent: str | None
    pivot: tuple = (0.0, 0.0, 0.0)
    rot: tuple = (0.0, 0.0, 0.0)  # degrees
    boxes: list = field(default_factory=list)


class Model:
    def __init__(self, name: str, class_prefix: str, tex_size: tuple):
        self.name = name
        self.class_prefix = class_prefix
        self.tex_w, self.tex_h = tex_size
        self.bones: dict[str, Bone] = {}
        self.order: list[str] = []
        self.animations: dict = {}

    # ---- description -------------------------------------------------------------------
    def bone(self, name, parent=None, pivot=(0, 0, 0), rot=(0, 0, 0)):
        if name in self.bones:
            raise ValueError("duplicate bone " + name)
        if parent is not None and parent not in self.bones:
            raise ValueError(f"bone {name}: unknown parent {parent}")
        self.bones[name] = Bone(name, parent, tuple(map(float, pivot)), tuple(map(float, rot)))
        self.order.append(name)
        return name

    def box(self, bone, origin, size, inflate=0.0, tag=""):
        size = tuple(int(round(s)) for s in size)
        if min(size) < 0:
            raise ValueError("negative box size")
        b = Box(tuple(map(float, origin)), size, float(inflate), tag)
        b.bone = self.bones[bone]
        self.bones[bone].boxes.append(b)
        return b

    def anim(self, name, length, looping, channels):
        """channels: {bone: {"rotation"|"position"|"scale": [(t, (x, y, z), "linear"|"catmullrom")]}}"""
        for bone in channels:
            if bone != "root" and bone not in self.bones:
                raise ValueError(f"animation {name}: unknown bone {bone}")
        self.animations[name] = (float(length), bool(looping), channels)

    # ---- packing -----------------------------------------------------------------------
    def pack(self):
        boxes = [b for n in self.order for b in self.bones[n].boxes]
        cells = []
        for b in boxes:
            w, h, d = b.size
            cells.append((max(1, 2 * d + 2 * w), max(1, d + h), b))
        cells.sort(key=lambda c: (-c[1], -c[0]))
        # skyline packer: each cell goes where its top edge ends lowest (then leftmost)
        sky = [0] * self.tex_w
        used = 0
        for cw, ch, b in cells:
            if cw > self.tex_w:
                raise ValueError(f"box {b.bone.name} {b.size} wider than texture")
            best = None
            for x in range(0, self.tex_w - cw + 1):
                top = max(sky[x:x + cw])
                if best is None or top < best[0]:
                    best = (top, x)
            top, x = best
            b.uv = (x, top)
            for i in range(x, x + cw):
                sky[i] = top + ch
            used = max(used, top + ch)
        if used > self.tex_h:
            raise ValueError(f"{self.name}: boxes need {used} rows, texture has {self.tex_h}")
        return used

    # ---- transforms --------------------------------------------------------------------
    def bone_matrix(self, name):
        """4x4 bone-space -> entity-space matrix for the default pose (vanilla translateAndRotate)."""
        bone = self.bones[name]
        local = np.eye(4)
        local[:3, 3] = bone.pivot
        rx, ry, rz = (math.radians(a) for a in bone.rot)
        local[:3, :3] = _rot_z(rz) @ _rot_y(ry) @ _rot_x(rx)
        if bone.parent is None:
            return local
        return self.bone_matrix(bone.parent) @ local

    # ---- outputs -----------------------------------------------------------------------
    def write_java_geometry(self):
        cls = self.class_prefix + "ModelGeometry"
        lines = [
            f"package {JAVA_PACKAGE};",
            "",
            "import net.minecraft.client.model.geom.PartPose;",
            "import net.minecraft.client.model.geom.builders.CubeDeformation;",
            "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
            "import net.minecraft.client.model.geom.builders.LayerDefinition;",
            "import net.minecraft.client.model.geom.builders.MeshDefinition;",
            "import net.minecraft.client.model.geom.builders.PartDefinition;",
            "",
            "/**",
            f" * GENERATED by build_scripts/creatures/{self.name}.py (ruling C-2). Do not edit by hand:",
            " * change the Python model and regenerate, so the texture net and the boxes stay in step.",
            " */",
            f"public final class {cls} {{",
            f"    public static final int TEXTURE_WIDTH = {self.tex_w};",
            f"    public static final int TEXTURE_HEIGHT = {self.tex_h};",
            "    /** Every bone, parents before children. */",
            "    public static final String[] BONES = {" + ", ".join(f'"{n}"' for n in self.order) + "};",
            "",
            f"    private {cls}() {{}}",
            "",
            "    public static LayerDefinition createBodyLayer() {",
            "        MeshDefinition mesh = new MeshDefinition();",
            "        PartDefinition root = mesh.getRoot();",
        ]
        for n in self.order:
            bone = self.bones[n]
            parent = "root" if bone.parent is None else _jvar(bone.parent)
            cubes = "CubeListBuilder.create()"
            for b in bone.boxes:
                (ox, oy, oz), (w, h, d) = b.origin, b.size
                cubes += (f".texOffs({b.uv[0]}, {b.uv[1]}).addBox({_f(ox)}F, {_f(oy)}F, {_f(oz)}F, "
                          f"{_f(w)}F, {_f(h)}F, {_f(d)}F, new CubeDeformation({_f(b.inflate)}F))")
            px, py, pz = bone.pivot
            rx, ry, rz = (math.radians(a) for a in bone.rot)
            if any(abs(a) > 1e-9 for a in (rx, ry, rz)):
                pose = f"PartPose.offsetAndRotation({_f(px)}F, {_f(py)}F, {_f(pz)}F, {_f(rx)}F, {_f(ry)}F, {_f(rz)}F)"
            else:
                pose = f"PartPose.offset({_f(px)}F, {_f(py)}F, {_f(pz)}F)"
            lines.append(f"        PartDefinition {_jvar(n)} = {parent}.addOrReplaceChild(\"{n}\", {cubes},")
            lines.append(f"                {pose});")
        lines.append(f"        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);")
        lines.append("    }")
        lines.append("}")
        os.makedirs(JAVA_DIR, exist_ok=True)
        path = os.path.join(JAVA_DIR, cls + ".java")
        with open(path, "w", newline="\n") as f:
            f.write("\n".join(lines) + "\n")
        return path

    def write_java_animations(self):
        cls = self.class_prefix + "Animations"
        lines = [
            f"package {JAVA_PACKAGE};",
            "",
            "import net.minecraft.client.animation.AnimationChannel;",
            "import net.minecraft.client.animation.AnimationDefinition;",
            "import net.minecraft.client.animation.Keyframe;",
            "import net.minecraft.client.animation.KeyframeAnimations;",
            "",
            "/**",
            f" * GENERATED by build_scripts/creatures/{self.name}.py (ruling C-2). Vanilla keyframe",
            " * animations (ruling C-1). Do not edit by hand.",
            " */",
            f"public final class {cls} {{",
            f"    private {cls}() {{}}",
            "",
        ]
        for name, (length, looping, channels) in self.animations.items():
            const = name.upper()
            body = f"AnimationDefinition.Builder.withLength({_f(length)}F)"
            if looping:
                body += ".looping()"
            for bone, chans in channels.items():
                for target, frames in chans.items():
                    tgt = {"rotation": "ROTATION", "position": "POSITION", "scale": "SCALE"}[target]
                    vec = {"rotation": "degreeVec", "position": "posVec", "scale": "scaleVec"}[target]
                    kfs = []
                    for t, (x, y, z), interp in frames:
                        ip = "CATMULLROM" if interp == "catmullrom" else "LINEAR"
                        kfs.append(f"new Keyframe({_f(t)}F, KeyframeAnimations.{vec}({_f(x)}F, {_f(y)}F, {_f(z)}F), "
                                   f"AnimationChannel.Interpolations.{ip})")
                    body += (f"\n            .addAnimation(\"{bone}\", new AnimationChannel(AnimationChannel.Targets.{tgt},\n                "
                             + ",\n                ".join(kfs) + "))")
            body += "\n            .build()"
            lines.append(f"    public static final AnimationDefinition {const} = {body};")
            lines.append("")
        lines.append("}")
        os.makedirs(JAVA_DIR, exist_ok=True)
        path = os.path.join(JAVA_DIR, cls + ".java")
        with open(path, "w", newline="\n") as f:
            f.write("\n".join(lines) + "\n")
        return path

    def paint(self, painter: Callable, out_name: str | None = None, uvmap: bool = False):
        """painter(p, n, box, face, s, t) -> (r, g, b[, a]). p: entity-space point (numpy 3),
        n: entity-space outward normal, box: the Box, face: 'top'|'bottom'|'west'|'east'|'north'|'south',
        (s, t): face-local coordinates in [0, 1] (s across, t down the face as laid out)."""
        img = np.zeros((self.tex_h, self.tex_w, 4), dtype=np.uint8)
        for n in self.order:
            m = self.bone_matrix(n)
            rot = m[:3, :3]
            for b in self.bones[n].boxes:
                for face, (fx, fy, fw, fh), point_fn, normal in _faces(b):
                    if fw <= 0 or fh <= 0:
                        continue
                    nw = rot @ np.array(normal, dtype=float)
                    for j in range(fh):
                        for i in range(fw):
                            s, t = (i + 0.5) / fw, (j + 0.5) / fh
                            local = np.array(point_fn(s, t) + (1.0,))
                            p = (m @ local)[:3]
                            c = painter(p, nw, b, face, s, t)
                            if len(c) == 3:
                                c = (*c, 255)
                            img[fy + j, fx + i] = [int(max(0, min(255, round(v)))) for v in c]
        os.makedirs(TEX_DIR, exist_ok=True)
        path = os.path.join(TEX_DIR, (out_name or self.name) + ".png")
        Image.fromarray(img, "RGBA").save(path)
        if uvmap:
            self._write_uvmap(path.replace(".png", "_uvmap.png"))
        return path

    def _write_uvmap(self, path):
        from PIL import ImageDraw
        im = Image.new("RGBA", (self.tex_w * 4, self.tex_h * 4), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        colours = {"top": (255, 80, 80), "bottom": (80, 80, 255), "north": (80, 255, 80),
                   "south": (255, 255, 80), "west": (255, 80, 255), "east": (80, 255, 255)}
        for n in self.order:
            for b in self.bones[n].boxes:
                for face, (fx, fy, fw, fh), _, _ in _faces(b):
                    if fw <= 0 or fh <= 0:
                        continue
                    d.rectangle([fx * 4, fy * 4, (fx + fw) * 4 - 1, (fy + fh) * 4 - 1], outline=colours[face])
                d.text((b.uv[0] * 4 + 2, b.uv[1] * 4 + 2), n[:10], fill=(255, 255, 255))
        im.save(path)


def _faces(b: Box):
    """(face, rect, point_fn(s, t) -> bone-space point, bone-space normal) for the six faces."""
    (x0, y0, z0), (w, h, d) = b.origin, b.size
    i = b.inflate
    X0, Y0, Z0 = x0 - i, y0 - i, z0 - i
    X1, Y1, Z1 = x0 + w + i, y0 + h + i, z0 + d + i
    u, v = b.uv
    lx, ly, lz = X1 - X0, Y1 - Y0, Z1 - Z0
    return [
        ("top", (u + d, v, w, d), lambda s, t: (X0 + s * lx, Y0, Z1 - t * lz), (0, -1, 0)),
        ("bottom", (u + d + w, v, w, d), lambda s, t: (X0 + s * lx, Y1, Z1 - t * lz), (0, 1, 0)),
        ("west", (u, v + d, d, h), lambda s, t: (X0, Y0 + t * ly, Z1 - s * lz), (-1, 0, 0)),
        ("north", (u + d, v + d, w, h), lambda s, t: (X0 + s * lx, Y0 + t * ly, Z0), (0, 0, -1)),
        ("east", (u + d + w, v + d, d, h), lambda s, t: (X1, Y0 + t * ly, Z0 + s * lz), (1, 0, 0)),
        ("south", (u + 2 * d + w, v + d, w, h), lambda s, t: (X1 - s * lx, Y0 + t * ly, Z1), (0, 0, 1)),
    ]


def _rot_x(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def _rot_y(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def _rot_z(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def _jvar(name):
    parts = name.split("_")
    return parts[0] + "".join(p.title() for p in parts[1:]) + "Part"


def _f(v):
    v = float(v)
    if abs(v - round(v)) < 1e-6:
        return f"{int(round(v))}.0"
    return f"{v:.4f}".rstrip("0")


# ---- painting helpers (shared by species scripts) ----------------------------------------

def hash_noise(*xs, seed=0):
    """Deterministic value noise in [0, 1) from integer-ish coordinates."""
    h = seed * 374761393
    for x in xs:
        h = (h ^ (int(math.floor(x)) * 668265263)) & 0xFFFFFFFF
        h = (h * 2246822519 + 3266489917) & 0xFFFFFFFF
    h ^= h >> 15
    h = (h * 2246822519) & 0xFFFFFFFF
    h ^= h >> 13
    return (h & 0xFFFF) / 65536.0


def smooth_noise3(p, scale, seed=0):
    """Trilinear value noise at p / scale, in [0, 1)."""
    x, y, z = p[0] / scale, p[1] / scale, p[2] / scale
    xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - xi, y - yi, z - zi
    fx, fy, fz = (f * f * (3 - 2 * f) for f in (fx, fy, fz))
    acc = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (fx if dx else 1 - fx) * (fy if dy else 1 - fy) * (fz if dz else 1 - fz)
                acc += w * hash_noise(xi + dx, yi + dy, zi + dz, seed=seed)
    return acc


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))


def shade(c, k):
    return tuple(max(0, min(255, v * k)) for v in c[:3]) + tuple(c[3:])


def hexc(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def edge_factor(s, t, w, h, px=1.0):
    """1 on the face's outermost texel ring, falling to 0 inside: for soft cartoon edges."""
    ds = min(s * w, (1 - s) * w)
    dt = min(t * h, (1 - t) * h)
    dmin = min(ds, dt)
    return max(0.0, 1.0 - dmin / px)
